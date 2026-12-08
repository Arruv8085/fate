package model;

public enum SphereType {
    LOVE("Любовь"),
    CAREER("Карьера"),
    HEALTH("Здоровье"),
    FINANCE("Финансы"),
    OTHER("Другое");

    private final String title;

    SphereType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
