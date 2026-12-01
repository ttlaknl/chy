package com.longcare.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "message_template")
public class MessageTemplate {
    @Id
    private String id;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String channel;
    @Column(nullable = false)
    private String scene;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getScene() { return scene; }
    public void setScene(String scene) { this.scene = scene; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
