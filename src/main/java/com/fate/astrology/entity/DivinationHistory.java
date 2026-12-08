package com.fate.astrology.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "divination_history")
public class DivinationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_email", nullable = false)
    private String userEmail;

    @Column(name = "sphere_type", nullable = false)
    private String sphereType;

    @Column(name = "card_count", nullable = false)
    private Integer cardCount;

    @Column(name = "user_question", length = 1000)
    private String userQuestion;

    @Column(name = "ai_response", length = 5000)
    private String aiResponse;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public DivinationHistory() {
        this.createdAt = LocalDateTime.now();
    }

    public DivinationHistory(String userEmail, String sphereType, Integer cardCount, String userQuestion, String aiResponse) {
        this.userEmail = userEmail;
        this.sphereType = sphereType;
        this.cardCount = cardCount;
        this.userQuestion = userQuestion;
        this.aiResponse = aiResponse;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
    public String getSphereType() { return sphereType; }
    public void setSphereType(String sphereType) { this.sphereType = sphereType; }
    public Integer getCardCount() { return cardCount; }
    public void setCardCount(Integer cardCount) { this.cardCount = cardCount; }
    public String getUserQuestion() { return userQuestion; }
    public void setUserQuestion(String userQuestion) { this.userQuestion = userQuestion; }
    public String getAiResponse() { return aiResponse; }
    public void setAiResponse(String aiResponse) { this.aiResponse = aiResponse; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
