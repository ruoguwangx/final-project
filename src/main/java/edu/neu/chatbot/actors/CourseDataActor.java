package edu.neu.chatbot.actors;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.neu.chatbot.model.Course;

import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

public final class CourseDataActor extends AbstractBehavior<CourseDataActor.Command> {

    public sealed interface Command {}

    public static final class GetCourse implements Command {
        public final String code;
        public final ActorRef<CourseReply> replyTo;
        public GetCourse(String code, ActorRef<CourseReply> replyTo) {
            this.code = code;
            this.replyTo = replyTo;
        }
    }

    public static final class ListAll implements Command {
        public final ActorRef<CourseListReply> replyTo;
        public ListAll(ActorRef<CourseListReply> replyTo) { this.replyTo = replyTo; }
    }

    public static final class SearchByKeyword implements Command {
        public final String keyword;
        public final ActorRef<CourseListReply> replyTo;
        public SearchByKeyword(String keyword, ActorRef<CourseListReply> replyTo) {
            this.keyword = keyword;
            this.replyTo = replyTo;
        }
    }

    public static final class CourseReply {
        public final Optional<Course> course;
        public CourseReply(Optional<Course> course) { this.course = course; }
    }

    public static final class CourseListReply {
        public final List<Course> courses;
        public CourseListReply(List<Course> courses) { this.courses = courses; }
    }

    private final Map<String, Course> byCode;

    private CourseDataActor(ActorContext<Command> ctx, Map<String, Course> byCode) {
        super(ctx);
        this.byCode = byCode;
        ctx.getLog().info("CourseDataActor loaded {} courses", byCode.size());
    }

    public static Behavior<Command> create() {
        return Behaviors.setup(ctx -> new CourseDataActor(ctx, loadCourses()));
    }

    private static Map<String, Course> loadCourses() {
        try (InputStream in = CourseDataActor.class
                .getClassLoader().getResourceAsStream("courses.json")) {
            if (in == null) throw new IllegalStateException("courses.json not found on classpath");
            Course[] arr = new ObjectMapper().readValue(in, Course[].class);
            Map<String, Course> m = new LinkedHashMap<>();
            for (Course c : arr) m.put(c.code.toUpperCase(Locale.ROOT), c);
            return Collections.unmodifiableMap(m);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load courses.json", e);
        }
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(GetCourse.class, this::onGet)
                .onMessage(ListAll.class, this::onList)
                .onMessage(SearchByKeyword.class, this::onSearch)
                .build();
    }

    private Behavior<Command> onGet(GetCourse msg) {
        Course c = byCode.get(msg.code.toUpperCase(Locale.ROOT));
        msg.replyTo.tell(new CourseReply(Optional.ofNullable(c)));
        return this;
    }

    private Behavior<Command> onList(ListAll msg) {
        msg.replyTo.tell(new CourseListReply(new ArrayList<>(byCode.values())));
        return this;
    }

    private Behavior<Command> onSearch(SearchByKeyword msg) {
        String kw = msg.keyword.toLowerCase(Locale.ROOT);
        List<Course> hits = byCode.values().stream()
                .filter(c -> (c.title != null && c.title.toLowerCase(Locale.ROOT).contains(kw))
                        || (c.description != null && c.description.toLowerCase(Locale.ROOT).contains(kw)))
                .collect(Collectors.toList());
        msg.replyTo.tell(new CourseListReply(hits));
        return this;
    }
}
