package edu.neu.chatbot.actors;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.Terminated;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;
import edu.neu.chatbot.model.ChatResponse;

import java.util.HashMap;
import java.util.Map;

/**
 * Routes inbound chat requests to the right per-session actor, spawning
 * on first contact. Acts as the single HTTP-facing entry point for chat.
 */
public final class SessionManagerActor extends AbstractBehavior<SessionManagerActor.Command> {

    public sealed interface Command {}

    public static final class RouteChat implements Command {
        public final String sessionId;
        public final String message;
        public final ActorRef<ChatResponse> replyTo;
        public RouteChat(String sessionId, String message, ActorRef<ChatResponse> replyTo) {
            this.sessionId = sessionId;
            this.message = message;
            this.replyTo = replyTo;
        }
    }

    private record SessionTerminated(String sessionId) implements Command {}

    private final ActorRef<IntentRecognitionActor.Classify> intentActor;
    private final ActorRef<CourseDataActor.Command> courseDataActor;
    private final Map<String, ActorRef<UserSessionActor.Command>> sessions = new HashMap<>();

    private SessionManagerActor(ActorContext<Command> ctx,
                                ActorRef<IntentRecognitionActor.Classify> intentActor,
                                ActorRef<CourseDataActor.Command> courseDataActor) {
        super(ctx);
        this.intentActor = intentActor;
        this.courseDataActor = courseDataActor;
    }

    public static Behavior<Command> create(ActorRef<IntentRecognitionActor.Classify> intentActor,
                                           ActorRef<CourseDataActor.Command> courseDataActor) {
        return Behaviors.setup(ctx -> new SessionManagerActor(ctx, intentActor, courseDataActor));
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(RouteChat.class,         this::onRoute)
                .onMessage(SessionTerminated.class, this::onSessionTerminated)
                .onSignal(Terminated.class,         this::onChildTerminated)
                .build();
    }

    private Behavior<Command> onRoute(RouteChat msg) {
        String sid = (msg.sessionId == null || msg.sessionId.isBlank()) ? "anonymous" : msg.sessionId;
        ActorRef<UserSessionActor.Command> session = sessions.computeIfAbsent(sid, this::spawnSession);
        session.tell(new UserSessionActor.Chat(sid, msg.message, msg.replyTo));
        return this;
    }

    private ActorRef<UserSessionActor.Command> spawnSession(String sid) {
        ActorRef<UserSessionActor.Command> ref = getContext().spawn(
                UserSessionActor.create(sid, intentActor, courseDataActor),
                "session-" + sanitize(sid));
        getContext().watch(ref);
        getContext().getLog().info("Spawned session actor for '{}' (now {} active)", sid, sessions.size() + 1);
        return ref;
    }

    private Behavior<Command> onSessionTerminated(SessionTerminated msg) {
        sessions.remove(msg.sessionId);
        return this;
    }

    private Behavior<Command> onChildTerminated(Terminated t) {
        sessions.entrySet().removeIf(e -> e.getValue().equals(t.getRef()));
        getContext().getLog().info("Session actor terminated; {} active", sessions.size());
        return this;
    }

    private static String sanitize(String s) {
        return s.replaceAll("[^a-zA-Z0-9_-]", "_");
    }
}
