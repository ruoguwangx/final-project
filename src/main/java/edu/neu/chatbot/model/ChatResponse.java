package edu.neu.chatbot.model;

import java.util.List;

public final class ChatResponse {
    public String sessionId;
    public String reply;
    public Intent intent;
    public List<String> entities;

    public ChatResponse() {}

    public ChatResponse(String sessionId, String reply, Intent intent, List<String> entities) {
        this.sessionId = sessionId;
        this.reply = reply;
        this.intent = intent;
        this.entities = entities;
    }
}
