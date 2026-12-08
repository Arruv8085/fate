package com.fate.astrology.dto;

public class CardOfDayDto {
    private Long id;
    private String cardName;
    private String arcanaType;
    private String shortPrediction;
    private String keywords;   // Соответствует строке "Победа · Воля · Движение" под картой в макете
    private String imageUrl;   // Ссылка на реальное фото карты
    private boolean isDirect;  // Направление карты (true — прямая, false — перевернутая)

    // Конструктор по умолчанию (обязателен для Spring Boot)
    public CardOfDayDto() {}

    // Явные Геттеры и Сеттеры — теперь IntelliJ IDEA мгновенно увидит их и уберет всю красноту!
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCardName() { return cardName; }
    public void setCardName(String cardName) { this.cardName = cardName; }

    public String getArcanaType() { return arcanaType; }
    public void setArcanaType(String arcanaType) { this.arcanaType = arcanaType; }

    public String getShortPrediction() { return shortPrediction; }
    public void setShortPrediction(String shortPrediction) { this.shortPrediction = shortPrediction; }

    public String getKeywords() { return keywords; }
    public void setKeywords(String keywords) { this.keywords = keywords; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public boolean isDirect() { return isDirect; }
    public void setDirect(boolean direct) { isDirect = direct; }
}
