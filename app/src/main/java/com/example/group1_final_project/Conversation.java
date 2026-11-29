package com.example.group1_final_project;

public class Conversation {

    private String id;
    private String title;

    public Conversation(String id, String title) {
        this.id = id;
        this.title = title;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }
}