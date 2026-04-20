package edu.neu.chatbot;

import akka.actor.typed.ActorRef;
import akka.actor.typed.ActorSystem;
import akka.actor.typed.javadsl.AskPattern;
import akka.http.javadsl.Http;
import akka.http.javadsl.marshallers.jackson.Jackson;
import akka.http.javadsl.model.StatusCode;
import akka.http.javadsl.model.StatusCodes;
import akka.http.javadsl.server.AllDirectives;
import akka.http.javadsl.server.Route;
import edu.neu.chatbot.actors.CourseDataActor;
import edu.neu.chatbot.actors.IntentRecognitionActor;
import edu.neu.chatbot.actors.SessionManagerActor;
import edu.neu.chatbot.model.ChatRequest;
import edu.neu.chatbot.model.ChatResponse;
import edu.neu.chatbot.model.IntentResult;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.function.Function;

public final class HttpServer extends AllDirectives {

    private static final Duration ASK_TIMEOUT = Duration.ofSeconds(5);

    private final ActorSystem<?> system;
    private final ActorHandles handles;

    private HttpServer(ActorSystem<?> system, ActorHandles handles) {
        this.system = system;
        this.handles = handles;
    }

    public static void start(ActorSystem<?> system, ActorHandles handles, String host, int port) {
        Route routes = new HttpServer(system, handles).routes();
        Http.get(system).newServerAt(host, port).bind(routes)
                .whenComplete((b, err) -> {
                    if (err != null) {
                        system.log().error("HTTP bind failed", err);
                        system.terminate();
                    } else {
                        system.log().info("Chatbot listening at http://{}:{}/",
                                b.localAddress().getHostString(), b.localAddress().getPort());
                    }
                });
    }

    // ---------- route tree ----------

    private Route routes() {
        return concat(
                pathPrefix("api", () -> concat(
                        path("health",        this::healthRoute),
                        path("chat",          this::chatRoute),
                        pathPrefix("courses", this::coursesRoutes),
                        path("intent",        this::intentRoute)
                )),
                pathSingleSlash(this::indexRoute),
                path("index.html",            this::indexRoute)
        );
    }

    private Route coursesRoutes() {
        return concat(
                pathEndOrSingleSlash(this::listCoursesRoute),
                path(this::getCourseRoute)
        );
    }

    // ---------- endpoints ----------

    private Route indexRoute() {
        return get(() -> getFromResource("web/index.html"));
    }

    private Route healthRoute() {
        return get(() -> json(StatusCodes.OK, Map.of(
                "status",    "ok",
                "service",   "course-chatbot",
                "milestone", "M3",
                "timestamp", Instant.now().toString()
        )));
    }

    private Route chatRoute() {
        return post(() -> entity(Jackson.unmarshaller(ChatRequest.class), req -> {
            if (req.message == null || req.message.isBlank()) {
                return json(StatusCodes.BAD_REQUEST,
                        Map.of("error", "message must not be empty"));
            }
            String sid = (req.sessionId == null || req.sessionId.isBlank())
                    ? "anonymous" : req.sessionId;
            return this.<SessionManagerActor.Command, ChatResponse>ask(
                    handles.sessionManager,
                    replyTo -> new SessionManagerActor.RouteChat(sid, req.message, replyTo),
                    r -> json(StatusCodes.OK, r));
        }));
    }

    private Route listCoursesRoute() {
        return get(() -> this.<CourseDataActor.CourseListReply>askCourses(
                CourseDataActor.ListAll::new,
                reply -> json(StatusCodes.OK, reply.courses)));
    }

    private Route getCourseRoute(String code) {
        return get(() -> this.<CourseDataActor.CourseReply>askCourses(
                replyTo -> new CourseDataActor.GetCourse(code, replyTo),
                reply -> reply.course
                        .<Route>map(c -> json(StatusCodes.OK, c))
                        .orElseGet(() -> json(StatusCodes.NOT_FOUND,
                                Map.of("error", "course not found", "code", code)))));
    }

    private Route intentRoute() {
        return get(() -> parameter("q", q -> this.<IntentRecognitionActor.Classify, IntentResult>ask(
                handles.intent,
                replyTo -> new IntentRecognitionActor.Classify(q, replyTo),
                r -> json(StatusCodes.OK, Map.of(
                        "intent",      r.intent.name(),
                        "courseCodes", r.courseCodes,
                        "rawQuery",    r.rawQuery)))));
    }

    // ---------- helpers ----------

    private Route json(StatusCode status, Object body) {
        return complete(status, body, Jackson.marshaller());
    }

    private <R> Route askCourses(Function<ActorRef<R>, CourseDataActor.Command> build,
                                 Function<R, Route> onReply) {
        return ask(handles.courseData, build, onReply);
    }

    private <T, R> Route ask(ActorRef<T> target,
                             Function<ActorRef<R>, T> build,
                             Function<R, Route> onReply) {
        CompletionStage<R> f = AskPattern.ask(target, build::apply, ASK_TIMEOUT, system.scheduler());
        return onSuccess(f, onReply::apply);
    }
}
