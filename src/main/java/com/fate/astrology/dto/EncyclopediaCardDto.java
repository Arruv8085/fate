package com.fate.astrology.dto;

public class EncyclopediaCardDto {
    private Long id;
    private String nameRu;
    private String arcanaType;
    private String suit;
    private String description;

    // Расширенная информация о карте
    private String keywords;
    private String astrology;
    private String symbolism;
    private String advice;
    private String warning;

    // Прямое положение
    private String directOther;
    private String directLove;
    private String directCareer;
    private String directFinance;
    private String directHealth;

    // Перевёрнутое положение
    private String reversedOther;
    private String reversedLove;
    private String reversedCareer;
    private String reversedFinance;
    private String reversedHealth;

    public EncyclopediaCardDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNameRu() { return nameRu; }
    public void setNameRu(String nameRu) { this.nameRu = nameRu; }

    public String getArcanaType() { return arcanaType; }
    public void setArcanaType(String arcanaType) { this.arcanaType = arcanaType; }

    public String getSuit() { return suit; }
    public void setSuit(String suit) { this.suit = suit; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getKeywords() { return keywords; }
    public void setKeywords(String keywords) { this.keywords = keywords; }

    public String getAstrology() { return astrology; }
    public void setAstrology(String astrology) { this.astrology = astrology; }

    public String getSymbolism() { return symbolism; }
    public void setSymbolism(String symbolism) { this.symbolism = symbolism; }

    public String getAdvice() { return advice; }
    public void setAdvice(String advice) { this.advice = advice; }

    public String getWarning() { return warning; }
    public void setWarning(String warning) { this.warning = warning; }

    public String getDirectOther() { return directOther; }
    public void setDirectOther(String directOther) { this.directOther = directOther; }

    public String getDirectLove() { return directLove; }
    public void setDirectLove(String directLove) { this.directLove = directLove; }

    public String getDirectCareer() { return directCareer; }
    public void setDirectCareer(String directCareer) { this.directCareer = directCareer; }

    public String getDirectFinance() { return directFinance; }
    public void setDirectFinance(String directFinance) { this.directFinance = directFinance; }

    public String getDirectHealth() { return directHealth; }
    public void setDirectHealth(String directHealth) { this.directHealth = directHealth; }

    public String getReversedOther() { return reversedOther; }
    public void setReversedOther(String reversedOther) { this.reversedOther = reversedOther; }

    public String getReversedLove() { return reversedLove; }
    public void setReversedLove(String reversedLove) { this.reversedLove = reversedLove; }

    public String getReversedCareer() { return reversedCareer; }
    public void setReversedCareer(String reversedCareer) { this.reversedCareer = reversedCareer; }

    public String getReversedFinance() { return reversedFinance; }
    public void setReversedFinance(String reversedFinance) { this.reversedFinance = reversedFinance; }

    public String getReversedHealth() { return reversedHealth; }
    public void setReversedHealth(String reversedHealth) { this.reversedHealth = reversedHealth; }
}
