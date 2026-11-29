package com.example.group1_final_project;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
public class Message {
    private final String text;
    private final boolean user;
    private final long timestamp;

    public Message(String text, boolean user) {
        this(text, user, System.currentTimeMillis());
    }

    public Message(String text, boolean user, long timestamp) {
        this.text = text;
        this.user = user;
        this.timestamp = timestamp;
    }

    public long getTimestamp() { return timestamp; }
    public String getContent() { return text; }
    public boolean isUser() { return user; }
    public String getFormattedTime() {
        return new SimpleDateFormat("hh:mm a", Locale.getDefault())
                .format(new Date(timestamp));
    }
}