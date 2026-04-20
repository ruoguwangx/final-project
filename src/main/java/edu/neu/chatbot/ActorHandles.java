package edu.neu.chatbot;

import akka.actor.typed.ActorRef;
import edu.neu.chatbot.actors.CourseDataActor;
import edu.neu.chatbot.actors.IntentRecognitionActor;
import edu.neu.chatbot.actors.SessionManagerActor;

public final class ActorHandles {
    public final ActorRef<CourseDataActor.Command> courseData;
    public final ActorRef<IntentRecognitionActor.Classify> intent;
    public final ActorRef<SessionManagerActor.Command> sessionManager;

    public ActorHandles(ActorRef<CourseDataActor.Command> courseData,
                        ActorRef<IntentRecognitionActor.Classify> intent,
                        ActorRef<SessionManagerActor.Command> sessionManager) {
        this.courseData = courseData;
        this.intent = intent;
        this.sessionManager = sessionManager;
    }
}
