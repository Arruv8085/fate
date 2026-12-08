package com.fate.astrology.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "interpretations")
public class Interpretation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_id", nullable = false)
    private Card card;

    // ИСПРАВЛЕНО: Меняем тип на String, так как в pgAdmin здесь лежит VARCHAR ("direct" / "reversed")
    @Column(name = "position", nullable = false)
    private String position;

    @Column(name = "meaning_love", length = 1500)
    private String meaningLove;

    @Column(name = "meaning_finance", length = 1500)
    private String meaningFinance;

    @Column(name = "meaning_career", length = 1500)
    private String meaningCareer;

    @Column(name = "meaning_health", length = 1500)
    private String meaningHealth;

    @Column(name = "meaning_other", length = 1500)
    private String meaningOther;

    @Column(name = "weight_love", nullable = false)
    private Integer weightLove;

    @Column(name = "weight_finance", nullable = false)
    private Integer weightFinance;

    @Column(name = "weight_career", nullable = false)
    private Integer weightCareer;

    @Column(name = "weight_health", nullable = false)
    private Integer weightHealth;

    @Column(name = "weight_other", nullable = false)
    private Integer weightOther;

    public Interpretation() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Card getCard() { return card; }
    public void setCard(Card card) { this.card = card; }

    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }

    public String getMeaningLove() { return meaningLove; }
    public void setMeaningLove(String meaningLove) { this.meaningLove = meaningLove; }

    public String getMeaningFinance() { return meaningFinance; }
    public void setMeaningFinance(String meaningFinance) { this.meaningFinance = meaningFinance; }

    public String getMeaningCareer() { return meaningCareer; }
    public void setMeaningCareer(String meaningCareer) { this.meaningCareer = meaningCareer; }

    public String getMeaningHealth() { return meaningHealth; }
    public void setMeaningHealth(String meaningHealth) { this.meaningHealth = meaningHealth; }

    public String getMeaningOther() { return meaningOther; }
    public void setMeaningOther(String meaningOther) { this.meaningOther = meaningOther; }

    public Integer getWeightLove() { return weightLove; }
    public void setWeightLove(Integer weightLove) { this.weightLove = weightLove; }

    public Integer getWeightFinance() { return weightFinance; }
    public void setWeightFinance(Integer weightFinance) { this.weightFinance = weightFinance; }

    public Integer getWeightCareer() { return weightCareer; }
    public void setWeightCareer(Integer weightCareer) { this.weightCareer = weightCareer; }

    public Integer getWeightHealth() { return weightHealth; }
    public void setWeightHealth(Integer weightHealth) { this.weightHealth = weightHealth; }

    public Integer getWeightOther() { return weightOther; }
    public void setWeightOther(Integer weightOther) { this.weightOther = weightOther; }
}
