package io.github.luizimcpi.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class Message {
    
    @JsonProperty("id")
    private String id;
    
    @JsonProperty("content")
    private String content;
    
    @JsonProperty("timestamp")
    private long timestamp;
    
    @JsonProperty("type")
    private String type;

    public Message() {}

    public Message(String id, String content, long timestamp, String type) {
        this.id = id;
        this.content = content;
        this.timestamp = timestamp;
        this.type = type;
    }

    // Getters e Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return "Message{" +
                "id='" + id + '\'' +
                ", content='" + content + '\'' +
                ", timestamp=" + timestamp +
                ", type='" + type + '\'' +
                '}';
    }
}

