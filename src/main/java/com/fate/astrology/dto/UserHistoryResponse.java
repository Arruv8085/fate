package com.fate.astrology.dto;

import java.util.List;

public class UserHistoryResponse {
    private String sphere;
    private String date;
    private String question;
    private List<HistoryCardDetail> cards;
    private String fullPrediction;

    public UserHistoryResponse(String sphere, String date, String question, List<HistoryCardDetail> cards, String fullPrediction) {
        this.sphere = sphere;
        this.date = date;
        this.question = question;
        this.cards = cards;
        this.fullPrediction = fullPrediction;
    }

    public String getSphere() { return sphere; }
    public void setSphere(String sphere) { this.sphere = sphere; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public List<HistoryCardDetail> getCards() { return cards; }
    public void setCards(List<HistoryCardDetail> cards) { this.cards = cards; }

    public String getFullPrediction() { return fullPrediction; }
    public void setFullPrediction(String fullPrediction) { this.fullPrediction = fullPrediction; }

    public static class HistoryCardDetail {
        private Long id;
        private String name;
        private boolean direct;

        public HistoryCardDetail(Long id, String name, boolean direct) {
            this.id = id;
            this.name = name;
            this.direct = direct;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public boolean isDirect() { return direct; }
        public void setDirect(boolean direct) { this.direct = direct; }
    }
}
