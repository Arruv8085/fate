package com.fate.astrology.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "history_cards")
public class HistoryCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "history_id", nullable = false)
    private Long historyId;

    @Column(name = "card_id", nullable = false)
    private Long cardId;

    @Column(name = "card_order", nullable = false)
    private Integer cardOrder;

    @Column(name = "is_direct", nullable = false)
    private Boolean isDirect;

    public HistoryCard() {
    }

    public HistoryCard(Long historyId, Long cardId, Integer cardOrder, Boolean isDirect) {
        this.historyId = historyId;
        this.cardId = cardId;
        this.cardOrder = cardOrder;
        this.isDirect = isDirect;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getHistoryId() { return historyId; }
    public void setHistoryId(Long historyId) { this.historyId = historyId; }

    public Long getCardId() { return cardId; }
    public void setCardId(Long cardId) { this.cardId = cardId; }

    public Integer getCardOrder() { return cardOrder; }
    public void setCardOrder(Integer cardOrder) { this.cardOrder = cardOrder; }

    public Boolean getIsDirect() { return isDirect; }
    public void setIsDirect(Boolean isDirect) { this.isDirect = isDirect; }
}
