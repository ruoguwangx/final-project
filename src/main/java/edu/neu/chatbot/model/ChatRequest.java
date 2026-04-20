package edu.neu.chatbot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class ChatRequest {
    public String sessionId;
    public String message;

    public ChatRequest() {}
}
