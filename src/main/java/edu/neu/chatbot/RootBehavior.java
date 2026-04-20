package edu.neu.chatbot;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.Behaviors;
import edu.neu.chatbot.actors.CourseDataActor;
import edu.neu.chatbot.actors.IntentRecognitionActor;
import edu.neu.chatbot.actors.SessionManagerActor;

import java.util.function.Consumer;

public final class RootBehavior {

    private RootBehavior() {}

    public static Behavior<Void> create(Consumer<ActorHandles> onReady) {
        return Behaviors.setup(ctx -> {
            ctx.getLog().info("RootBehavior starting — spawning child actors");

            ActorRef<CourseDataActor.Command> courseData =
                    ctx.spawn(CourseDataActor.create(), "course-data");
            ActorRef<IntentRecognitionActor.Classify> intent =
                    ctx.spawn(IntentRecognitionActor.create(), "intent-recognition");
            ActorRef<SessionManagerActor.Command> sessions =
                    ctx.spawn(SessionManagerActor.create(intent, courseData), "session-manager");

            onReady.accept(new ActorHandles(courseData, intent, sessions));
            ctx.getLog().info("All child actors ready");
            return Behaviors.empty();
        });
    }
}
