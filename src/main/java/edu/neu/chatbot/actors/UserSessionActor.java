package edu.neu.chatbot.actors;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;
import edu.neu.chatbot.model.ChatResponse;
import edu.neu.chatbot.model.Course;
import edu.neu.chatbot.model.Intent;
import edu.neu.chatbot.model.IntentResult;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * One instance per chat session. Orchestrates the ask chain:
 *   Chat  →  IntentRecognitionActor  →  CourseDataActor  →  formatted reply.
 *
 * State lives entirely in message payloads — the actor itself is (for M3)
 * stateless between turns. Multi-turn memory can be added in a later milestone.
 */
public final class UserSessionActor extends AbstractBehavior<UserSessionActor.Command> {

    private static final Duration ASK_TIMEOUT = Duration.ofSeconds(3);

    // ---------- public message protocol ----------

    public sealed interface Command {}

    /** Inbound user message. */
    public static final class Chat implements Command {
        public final String sessionId;
        public final String message;
        public final ActorRef<ChatResponse> replyTo;
        public Chat(String sessionId, String message, ActorRef<ChatResponse> replyTo) {
            this.sessionId = sessionId;
            this.message = message;
            this.replyTo = replyTo;
        }
    }

    // ---------- internal adapted messages ----------

    private record IntentReady(IntentResult result,
                               Chat original) implements Command {}

    private record CourseReady(Optional<Course> course,
                               String code,
                               Intent intent,
                               Chat original) implements Command {}

    private record CourseListReady(List<Course> courses,
                                   Intent intent,
                                   Chat original) implements Command {}

    private record AskFailed(Throwable cause,
                             Chat original) implements Command {}

    // ---------- dependencies ----------

    private final String sessionId;
    private final ActorRef<IntentRecognitionActor.Classify> intentActor;
    private final ActorRef<CourseDataActor.Command> courseDataActor;

    private UserSessionActor(ActorContext<Command> ctx,
                             String sessionId,
                             ActorRef<IntentRecognitionActor.Classify> intentActor,
                             ActorRef<CourseDataActor.Command> courseDataActor) {
        super(ctx);
        this.sessionId = sessionId;
        this.intentActor = intentActor;
        this.courseDataActor = courseDataActor;
        ctx.getLog().debug("UserSessionActor spawned for session {}", sessionId);
    }

    public static Behavior<Command> create(String sessionId,
                                           ActorRef<IntentRecognitionActor.Classify> intentActor,
                                           ActorRef<CourseDataActor.Command> courseDataActor) {
        return Behaviors.setup(ctx -> new UserSessionActor(ctx, sessionId, intentActor, courseDataActor));
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(Chat.class,             this::onChat)
                .onMessage(IntentReady.class,      this::onIntentReady)
                .onMessage(CourseReady.class,      this::onCourseReady)
                .onMessage(CourseListReady.class,  this::onCourseListReady)
                .onMessage(AskFailed.class,        this::onAskFailed)
                .build();
    }

    // ---------- step 1: classify intent ----------

    private Behavior<Command> onChat(Chat chat) {
        getContext().getLog().info("[{}] user> {}", sessionId, chat.message);
        getContext().ask(
                IntentResult.class,
                intentActor,
                ASK_TIMEOUT,
                replyTo -> new IntentRecognitionActor.Classify(chat.message, replyTo),
                (result, err) -> err != null
                        ? new AskFailed(err, chat)
                        : new IntentReady(result, chat));
        return this;
    }

    // ---------- step 2: route on intent ----------

    private Behavior<Command> onIntentReady(IntentReady m) {
        Intent intent = m.result.intent;
        List<String> codes = m.result.courseCodes;

        switch (intent) {
            case GREETING:
                return reply(m.original, intent, codes,
                        "Hi! Ask me about a Northeastern course, e.g. \"prereqs for CS5800\".");
            case UNKNOWN:
                return reply(m.original, intent, codes,
                        "Sorry, I didn't catch that. Try asking about a course code (e.g. CS5800) " +
                                "and what you want to know — prereqs, schedule, instructor, textbook.");
            case LIST_COURSES:
                askListAll(intent, m.original);
                return this;
            default:
                if (codes.isEmpty()) {
                    return reply(m.original, intent, codes,
                            "Which course are you asking about? Please include a course code like CS5800.");
                }
                askGetCourse(codes.get(0), intent, m.original);
                return this;
        }
    }

    private void askGetCourse(String code, Intent intent, Chat original) {
        getContext().ask(
                CourseDataActor.CourseReply.class,
                courseDataActor,
                ASK_TIMEOUT,
                replyTo -> new CourseDataActor.GetCourse(code, replyTo),
                (r, err) -> err != null
                        ? new AskFailed(err, original)
                        : new CourseReady(r.course, code, intent, original));
    }

    private void askListAll(Intent intent, Chat original) {
        getContext().ask(
                CourseDataActor.CourseListReply.class,
                courseDataActor,
                ASK_TIMEOUT,
                replyTo -> new CourseDataActor.ListAll(replyTo),
                (r, err) -> err != null
                        ? new AskFailed(err, original)
                        : new CourseListReady(r.courses, intent, original));
    }

    // ---------- step 3: format + reply ----------

    private Behavior<Command> onCourseReady(CourseReady m) {
        if (m.course.isEmpty()) {
            return reply(m.original, m.intent, List.of(m.code),
                    "I don't have information on " + m.code + " in my catalog.");
        }
        Course c = m.course.get();
        String text = switch (m.intent) {
            case PREREQUISITES -> formatPrereqs(c);
            case SCHEDULE      -> formatSchedule(c);
            case INSTRUCTOR    -> c.code + " is taught by " + safe(c.instructor) + ".";
            case FAQ           -> formatFaq(c);
            default            -> formatCourseInfo(c);
        };
        return reply(m.original, m.intent, List.of(c.code), text);
    }

    private Behavior<Command> onCourseListReady(CourseListReady m) {
        if (m.courses.isEmpty()) {
            return reply(m.original, m.intent, List.of(),
                    "No courses are currently available in the catalog.");
        }
        StringBuilder sb = new StringBuilder("We have ").append(m.courses.size()).append(" courses:\n");
        for (Course c : m.courses) {
            sb.append("  • ").append(c.code).append(" — ").append(c.title).append('\n');
        }
        return reply(m.original, m.intent, List.of(), sb.toString().stripTrailing());
    }

    private Behavior<Command> onAskFailed(AskFailed m) {
        getContext().getLog().error("[{}] ask failed", sessionId, m.cause);
        return reply(m.original, Intent.UNKNOWN, List.of(),
                "Sorry, something went wrong while looking that up. Please try again.");
    }

    // ---------- helpers ----------

    private Behavior<Command> reply(Chat original, Intent intent, List<String> entities, String text) {
        getContext().getLog().info("[{}] bot> ({}) {}", sessionId, intent, text.replace('\n', ' '));
        original.replyTo.tell(new ChatResponse(original.sessionId, text, intent, entities));
        return this;
    }

    private static String formatPrereqs(Course c) {
        if (c.prerequisites == null || c.prerequisites.isEmpty()) {
            return c.code + " has no listed prerequisites.";
        }
        return c.code + " requires: " + String.join(", ", c.prerequisites) + ".";
    }

    private static String formatSchedule(Course c) {
        StringBuilder sb = new StringBuilder(c.code).append(" meets ").append(safe(c.schedule));
        if (c.terms != null && !c.terms.isEmpty()) {
            sb.append(" (offered ").append(String.join(", ", c.terms)).append(")");
        }
        if (c.examDate != null && !c.examDate.isBlank()) {
            sb.append(". Final exam: ").append(c.examDate);
        }
        return sb.append('.').toString();
    }

    private static String formatFaq(Course c) {
        if (c.faq == null || c.faq.isEmpty()) {
            return "No FAQ on file for " + c.code + ".";
        }
        StringBuilder sb = new StringBuilder(c.code).append(" FAQ:\n");
        c.faq.forEach((k, v) -> sb.append("  • ").append(k).append(": ").append(v).append('\n'));
        return sb.toString().stripTrailing();
    }

    private static String formatCourseInfo(Course c) {
        return c.code + " — " + c.title + " (" + c.credits + " credits).\n" + safe(c.description);
    }

    private static String safe(String s) {
        return (s == null || s.isBlank()) ? "TBA" : s;
    }
}
