package edu.neu.chatbot;

import akka.actor.typed.ActorSystem;

import java.util.concurrent.CompletableFuture;

public final class ChatbotApp {

    public static void main(String[] args) {
        CompletableFuture<ActorHandles> handlesFuture = new CompletableFuture<>();
        ActorSystem<Void> system = ActorSystem.create(
                RootBehavior.create(handlesFuture::complete), "course-chatbot");

        ActorHandles handles = handlesFuture.join();
        String host = system.settings().config().getString("chatbot.http.host");
        int port = system.settings().config().getInt("chatbot.http.port");
        HttpServer.start(system, handles, host, port);
    }
}
