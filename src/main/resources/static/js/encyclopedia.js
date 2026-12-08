document.addEventListener("DOMContentLoaded", () => {
    // =========================================================
    // 1. НОРМАЛИЗАЦИЯ КЛЮЧЕВЫХ СЛОВ НА ПРЕВЬЮ КАРТ
    // =========================================================
    document.querySelectorAll(".arcana-item").forEach((card) => {
        const rawKw = (card.getAttribute("data-keywords") || "").replace(/\*\*/g, "").trim();
        const isBroken =
            rawKw.length > 48 ||
            rawKw.includes("|||") ||
            rawKw.toLowerCase().includes("ключевые слова") ||
            rawKw.toLowerCase().includes("соответствие") ||
            rawKw.toLowerCase().includes("примечания");

        const cleanKw = isBroken || !rawKw ? "Тайна · Судьба · Путь" : rawKw;
        card.setAttribute("data-keywords", cleanKw);

        const hoverSpan = card.querySelector(".arcana-item__hover span");
        if (hoverSpan) {
            hoverSpan.textContent = cleanKw;
        }
    });

    // =========================================================
    // 2. ПОИСК И ПЛАВНАЯ ФИЛЬТРАЦИЯ КОЛОДЫ
    // =========================================================
    const searchInput = document.getElementById("cardSearchInput");
    const clearSearchBtn = document.getElementById("clearSearchBtn");
    const ribbonTabs = document.querySelectorAll(".ribbon-tab");
    const cardsCounter = document.getElementById("cardsCounter");
    const emptySearchState = document.getElementById("emptySearchState");
    const emptyResetBtn = document.getElementById("emptyResetBtn");
    const cardItems = Array.from(document.querySelectorAll(".arcana-item"));

    let activeFilter = "ALL";
    let filterTimer = null;

    const matchesFilter = (card, query) => {
        const name = (card.getAttribute("data-name") || "").toLowerCase();
        const keywords = (card.getAttribute("data-keywords") || "").toLowerCase();
        const arcana = (card.getAttribute("data-arcana") || "").toUpperCase();
        const suit = (card.getAttribute("data-suit") || "").toUpperCase();

        const matchesSearch =
            query === "" || name.includes(query) || keywords.includes(query);

        let matchesCategory = true;
        if (activeFilter === "STARCHIE") {
            matchesCategory = arcana === "STARCHIE";
        } else if (activeFilter === "MLADSHIE") {
            matchesCategory = arcana === "MLADSHIE";
        } else if (activeFilter !== "ALL") {
            matchesCategory = suit === activeFilter;
        }

        return matchesSearch && matchesCategory;
    };

    const runFiltering = (instant = false) => {
        const query = searchInput ? searchInput.value.toLowerCase().trim() : "";
        if (clearSearchBtn) {
            clearSearchBtn.classList.toggle("visible", query.length > 0);
        }

        clearTimeout(filterTimer);

        if (instant) {
            let visibleCount = 0;
            cardItems.forEach((card) => {
                const show = matchesFilter(card, query);
                card.classList.remove("is-filtering-out");
                card.classList.toggle("is-hidden", !show);
                if (show) visibleCount++;
            });
            if (cardsCounter) cardsCounter.textContent = `${visibleCount} карт`;
            if (emptySearchState) {
                emptySearchState.style.display = visibleCount === 0 ? "block" : "none";
            }
            return;
        }

        // Фаза 1: плавное затухание видимых карточек
        cardItems.forEach((card) => {
            if (!card.classList.contains("is-hidden")) {
                card.classList.add("is-filtering-out");
            }
        });

        // Фаза 2: обновление видимости и плавное появление
        filterTimer = setTimeout(() => {
            let visibleCount = 0;

            cardItems.forEach((card) => {
                const show = matchesFilter(card, query);
                if (show) {
                    card.classList.remove("is-hidden");
                    card.classList.add("is-filtering-out");
                    visibleCount++;

                    requestAnimationFrame(() => {
                        requestAnimationFrame(() => {
                            card.classList.remove("is-filtering-out");
                        });
                    });
                } else {
                    card.classList.add("is-hidden");
                    card.classList.remove("is-filtering-out");
                }
            });

            if (cardsCounter) {
                cardsCounter.textContent = `${visibleCount} карт`;
            }

            if (emptySearchState) {
                emptySearchState.style.display = visibleCount === 0 ? "block" : "none";
            }
        }, 220);
    };

    ribbonTabs.forEach((tab) => {
        tab.addEventListener("click", () => {
            if (tab.classList.contains("is-active")) return;
            ribbonTabs.forEach((t) => t.classList.remove("is-active"));
            tab.classList.add("is-active");
            activeFilter = tab.getAttribute("data-filter") || "ALL";
            runFiltering(false);
        });
    });

    if (searchInput) {
        searchInput.addEventListener("input", () => runFiltering(true));
    }

    if (clearSearchBtn) {
        clearSearchBtn.addEventListener("click", () => {
            if (searchInput) {
                searchInput.value = "";
                searchInput.focus();
            }
            runFiltering(true);
        });
    }

    if (emptyResetBtn) {
        emptyResetBtn.addEventListener("click", () => {
            if (searchInput) searchInput.value = "";
            activeFilter = "ALL";
            ribbonTabs.forEach((t) =>
                t.classList.toggle("is-active", t.getAttribute("data-filter") === "ALL")
            );
            runFiltering(false);
        });
    }

    // =========================================================
    // 3. ВЫЕЗЖАЮЩАЯ ПАНЕЛЬ С ОЧИСТКОЙ ТЕКСТОВ И 3D-ПЕРЕВОРОТОМ
    // =========================================================
    const overlay = document.getElementById("cardDetailOverlay");
    const closeBtn = document.getElementById("closeCardModalBtn");
    const posBtns = document.querySelectorAll(".pos-switch__btn");
    const cardStage = document.getElementById("sheetCardStage");
    let currentCard = null;

    const setText = (id, value) => {
        const el = document.getElementById(id);
        if (el) el.textContent = value;
    };

    const cleanLoreText = (rawText, maxSentences, fallbackText) => {
        if (!rawText) return fallbackText;

        const cleaned = rawText
            .replace(/\*\*/g, "")
            .replace(/#{1,6}\s*/g, "")
            .replace(/(Примечания|Практический совет|Предупреждение|Астрологическое соответствие|Символизм|Ключевые слова)\s*:?/gi, "")
            .replace(/\s+/g, " ")
            .trim();

        if (!cleaned || cleaned.length < 15) return fallbackText;

        const sentences = cleaned.match(/[^.!?]+[.!?]+/g);
        if (sentences && sentences.length > 0) {
            return sentences.slice(0, maxSentences).join(" ").trim();
        }

        return cleaned.length > 260 ? cleaned.slice(0, 257).trim() + "..." : cleaned;
    };

    const updateCardPosition = (cardEl, pos) => {
        if (!cardEl) return;
        const isRev = pos === "reversed";
        const prefix = isRev ? "data-reversed-" : "data-direct-";

        if (cardStage) {
            cardStage.classList.toggle("is-reversed", isRev);
        }

        setText("modalOther", cardEl.getAttribute(prefix + "other") || "Нет данных");
        setText("modalLove", cardEl.getAttribute(prefix + "love") || "Нет данных");
        setText("modalCareer", cardEl.getAttribute(prefix + "career") || "Нет данных");
        setText("modalFinance", cardEl.getAttribute(prefix + "finance") || "Нет данных");
        setText("modalHealth", cardEl.getAttribute(prefix + "health") || "Нет данных");
    };

    const openCardSheet = (card) => {
        currentCard = card;
        const id = card.getAttribute("data-id");
        const arcana =
            card.getAttribute("data-arcana") === "STARCHIE"
                ? "Старший Аркан"
                : "Младший Аркан";

        const imgEl = document.getElementById("modalCardImg");
        if (imgEl) imgEl.src = `/images/cards/${id}.png`;

        const rawAstro = (card.getAttribute("data-astrology") || "").replace(/\*\*/g, "").trim();
        const cleanAstro = rawAstro.length > 45 || !rawAstro ? "Карты Таро" : rawAstro;

        setText("modalCardTitle", card.getAttribute("data-name") || "");
        setText("modalCardMeta", arcana);
        setText("modalCardAstrology", cleanAstro);
        setText("modalCardKeywords", card.getAttribute("data-keywords") || "Карты · Судьба · Трактовки");

        setText(
            "modalSymbolism",
            cleanLoreText(
                card.getAttribute("data-symbolism"),
                3,
                "Глубокий символизм этого Аркана раскрывает скрытые грани человеческой души и направляет ищущего к истине."
            )
        );

        setText(
            "modalAdvice",
            cleanLoreText(
                card.getAttribute("data-advice"),
                2,
                "Доверьтесь потоку событий и прислушайтесь к внутреннему голосу."
            )
        );

        setText(
            "modalWarning",
            cleanLoreText(
                card.getAttribute("data-warning"),
                2,
                "Остерегайтесь поспешных выводов и иллюзий."
            )
        );

        posBtns.forEach((b) =>
            b.classList.toggle("active", b.getAttribute("data-pos") === "direct")
        );
        updateCardPosition(card, "direct");

        if (overlay) {
            overlay.classList.add("visible");
            document.body.style.overflow = "hidden";
        }
    };

    const closeCardSheet = () => {
        if (overlay) {
            overlay.classList.remove("visible");
            document.body.style.overflow = "";
        }
    };
    document.addEventListener("click", (e) => {
        const card = e.target.closest(".arcana-item");
        if (card) {
            openCardSheet(card);
        }
    });
    posBtns.forEach((btn) => {
        btn.addEventListener("click", () => {
            posBtns.forEach((b) => b.classList.remove("active"));
            btn.classList.add("active");
            updateCardPosition(currentCard, btn.getAttribute("data-pos"));
        });
    });
    if (closeBtn) closeBtn.addEventListener("click", closeCardSheet);
    if (overlay) {
        overlay.addEventListener("click", (e) => {
            if (e.target === overlay) closeCardSheet();
        });
    }
    document.addEventListener("keydown", (e) => {
        if (e.key === "Escape") closeCardSheet();
    });
    runFiltering(true);
});