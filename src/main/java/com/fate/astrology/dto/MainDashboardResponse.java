package com.fate.astrology.dto;

import java.util.Map;

public class MainDashboardResponse {
    private String username;
    private CardOfDayDto cardOfDay;
    private Map<String, String> horoscopes;

    // Конструктор по умолчанию
    public MainDashboardResponse() {}

    // Конструктор со всеми параметрами
    public MainDashboardResponse(String username, CardOfDayDto cardOfDay, Map<String, String> horoscopes) {
        this.username = username;
        this.cardOfDay = cardOfDay;
        this.horoscopes = horoscopes;
    }

    // Геттеры и Сеттеры (теперь методы точно существуют для компилятора!)
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public CardOfDayDto getCardOfDay() { return cardOfDay; }
    public void setCardOfDay(CardOfDayDto cardOfDay) { this.cardOfDay = cardOfDay; }

    public Map<String, String> getHoroscopes() { return horoscopes; }
    public void setHoroscopes(Map<String, String> horoscopes) { this.horoscopes = horoscopes; }
}
