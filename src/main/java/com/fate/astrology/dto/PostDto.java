package com.fate.astrology.dto;

import java.time.LocalDateTime;
import java.util.List;

public class PostDto {
    private Long id;
    private String authorName;
    private Long authorId;
    private String content;
    private LocalDateTime createdAt;
    private long likesCount;
    private boolean likedByCurrentUser;
    private List<CommentDto> comments;
    private String authorAvatarPath;
    private String imagePath;

    public String getImagePath() { return imagePath; }

    // Инстаграмные поля
    private long sharesCount;
    private long commentsCount;
    private boolean followingAuthor;

    // СТАРЫЙ КОНСТРУКТОР (для обратной совместимости)
    public PostDto(Long id, String authorName, Long authorId, String content, LocalDateTime createdAt, long likesCount, boolean likedByCurrentUser, List<CommentDto> comments) {
        this.id = id;
        this.authorName = authorName;
        this.authorId = authorId;
        this.content = content;
        this.createdAt = createdAt;
        this.likesCount = likesCount;
        this.likedByCurrentUser = likedByCurrentUser;
        this.comments = comments;
    }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    // НОВЫЙ РАСШИРЕННЫЙ КОНСТРУКТОР (на 11 аргументов для Инстаграм-ленты)
    public PostDto(Long id, String authorName, Long authorId, String content, LocalDateTime createdAt,
                   long likesCount, boolean likedByCurrentUser, List<CommentDto> comments,
                   long sharesCount, long commentsCount, boolean followingAuthor) {
        this.id = id;
        this.authorName = authorName;
        this.authorId = authorId;
        this.content = content;
        this.createdAt = createdAt;
        this.likesCount = likesCount;
        this.likedByCurrentUser = likedByCurrentUser;
        this.comments = comments;
        this.sharesCount = sharesCount;
        this.commentsCount = commentsCount;
        this.followingAuthor = followingAuthor;
    }

    public Long getId() { return id; }
    public String getAuthorName() { return authorName; }
    public Long getAuthorId() { return authorId; }
    public String getContent() { return content; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public long getLikesCount() { return likesCount; }
    public boolean isLikedByCurrentUser() { return likedByCurrentUser; }
    public List<CommentDto> getComments() { return comments; }
    public String getAuthorAvatarPath() { return authorAvatarPath; }
    public void setAuthorAvatarPath(String authorAvatarPath) { this.authorAvatarPath = authorAvatarPath; }
    public long getSharesCount() { return sharesCount; }
    public void setSharesCount(long sharesCount) { this.sharesCount = sharesCount; }
    public long getCommentsCount() { return commentsCount; }
    public void setCommentsCount(long commentsCount) { this.commentsCount = commentsCount; }
    public boolean isFollowingAuthor() { return followingAuthor; }
    public void setFollowingAuthor(boolean followingAuthor) { this.followingAuthor = followingAuthor; }
}
