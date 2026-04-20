package edu.neu.chatbot.actors;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;
import edu.neu.chatbot.model.Intent;
import edu.neu.chatbot.model.IntentResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IntentRecognitionActor extends AbstractBehavior<IntentRecognitionActor.Classify> {

    public static final class Classify {
        public final String text;
        public final ActorRef<IntentResult> replyTo;
        public Classify(String text, ActorRef<IntentResult> replyTo) {
            this.text = text;
            this.replyTo = replyTo;
        }
    }

    private static final Pattern COURSE_CODE = Pattern.compile(
            "\\b(CS|CSYE|INFO|DS)\\s?(\\d{4})\\b", Pattern.CASE_INSENSITIVE);

    private IntentRecognitionActor(ActorContext<Classify> ctx) { super(ctx); }

    public static Behavior<Classify> create() {
        return Behaviors.setup(IntentRecognitionActor::new);
    }

    @Override
    public Receive<Classify> createReceive() {
        return newReceiveBuilder().onMessage(Classify.class, this::onClassify).build();
    }

    private Behavior<Classify> onClassify(Classify msg) {
        IntentResult r = classify(msg.text);
        msg.replyTo.tell(r);
        return this;
    }

    static IntentResult classify(String raw) {
        String text = raw == null ? "" : raw.toLowerCase(Locale.ROOT).trim();
        List<String> codes = extractCodes(raw);

        if (text.isEmpty()) {
            return new IntentResult(Intent.UNKNOWN, codes, raw);
        }
        if (matchesAny(text, "hi", "hello", "hey", "yo")) {
            return new IntentResult(Intent.GREETING, codes, raw);
        }
        if (matchesAny(text, "prerequisite", "prereq", "pre-req", "before taking")) {
            return new IntentResult(Intent.PREREQUISITES, codes, raw);
        }
        if (matchesAny(text, "when", "time", "schedule", "meet", "exam", "class time")) {
            return new IntentResult(Intent.SCHEDULE, codes, raw);
        }
        if (matchesAny(text, "who teach", "instructor", "professor", "taught by", "teacher")) {
            return new IntentResult(Intent.INSTRUCTOR, codes, raw);
        }
        if (matchesAny(text, "textbook", "book", "policy", "grading", "late")) {
            return new IntentResult(Intent.FAQ, codes, raw);
        }
        if (matchesAny(text, "list course", "all course", "what course", "available course")) {
            return new IntentResult(Intent.LIST_COURSES, codes, raw);
        }
        if (!codes.isEmpty() || matchesAny(text, "about", "describe", "info", "tell me", "what is")) {
            return new IntentResult(Intent.COURSE_INFO, codes, raw);
        }
        return new IntentResult(Intent.UNKNOWN, codes, raw);
    }

    private static boolean matchesAny(String haystack, String... needles) {
        for (String n : needles) if (haystack.contains(n)) return true;
        return false;
    }

    private static List<String> extractCodes(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        Matcher m = COURSE_CODE.matcher(raw);
        while (m.find()) {
            out.add((m.group(1) + m.group(2)).toUpperCase(Locale.ROOT));
        }
        return out;
    }
}
