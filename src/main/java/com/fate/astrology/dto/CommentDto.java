package com.fate.astrology.dto;

import java.time.LocalDateTime;

public class CommentDto {
    private Long id;
    private String authorName;
    private String content;
    private LocalDateTime createdAt;
    private String authorAvatarPath;


    public CommentDto(Long id, String authorName, String content, LocalDateTime createdAt) {
        this.id = id;
        this.authorName = authorName;
        this.content = content;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getAuthorName() { return authorName; }
    public String getContent() { return content; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getAuthorAvatarPath() { return authorAvatarPath; }
    public void setAuthorAvatarPath(String authorAvatarPath) { this.authorAvatarPath = authorAvatarPath; }
}
