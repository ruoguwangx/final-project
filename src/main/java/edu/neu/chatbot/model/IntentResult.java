package edu.neu.chatbot.model;

import java.util.List;

public final class IntentResult {
    public final Intent intent;
    public final List<String> courseCodes;
    public final String rawQuery;

    public IntentResult(Intent intent, List<String> courseCodes, String rawQuery) {
        this.intent = intent;
        this.courseCodes = courseCodes;
        this.rawQuery = rawQuery;
    }
}
