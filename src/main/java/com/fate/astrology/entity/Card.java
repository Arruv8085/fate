package com.fate.astrology.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cards")
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name_ru", nullable = false)
    private String nameRu;

    @Column(name = "arcana_type", nullable = false)
    private String arcanaType;

    @Column(name = "image_path")
    private String imagePath;

    @Column(name = "keywords", length = 500)
    private String keywords;

    @Column(name = "astrology", length = 255)
    private String astrology;

    @Column(name = "symbolism", columnDefinition = "TEXT")
    private String symbolism;

    @Column(name = "advice", columnDefinition = "TEXT")
    private String advice;

    @Column(name = "warning", columnDefinition = "TEXT")
    private String warning;

    @OneToMany(mappedBy = "card", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Interpretation> interpretations = new ArrayList<>();

    public Card() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNameRu() { return nameRu; }
    public void setNameRu(String nameRu) { this.nameRu = nameRu; }

    public String getArcanaType() { return arcanaType; }
    public void setArcanaType(String arcanaType) { this.arcanaType = arcanaType; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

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

    public List<Interpretation> getInterpretations() { return interpretations; }
    public void setInterpretations(List<Interpretation> interpretations) { this.interpretations = interpretations; }
}
