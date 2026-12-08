let openedCardsCount = 0;

function spawnCardSparks(cardElement) {
    let container = cardElement.querySelector(".card-object__particles");
    if (!container) {
        container = document.createElement("div");
        container.className = "card-object__particles";
        cardElement.appendChild(container);
    }

    container.innerHTML = "";

    for (let i = 0; i < 22; i++) {
        const spark = document.createElement("span");
        spark.className = "spark";

        const size = 2 + Math.random() * 4.5;
        const angle = Math.random() * Math.PI * 2;
        const distance = 55 + Math.random() * 115;

        spark.style.width = `${size}px`;
        spark.style.height = `${size}px`;
        spark.style.left = "50%";
        spark.style.top = "50%";
        spark.style.opacity = "1";

        container.appendChild(spark);

        spark.animate(
            [
                { transform: "translate(-50%, -50%) translate(0, 0) scale(1)", opacity: 1 },
                {
                    transform: `translate(-50%, -50%) translate(${Math.cos(angle) * distance}px, ${Math.sin(angle) * distance}px) scale(0)`,
                    opacity: 0
                }
            ],
            {
                duration: 650 + Math.random() * 450,
                easing: "cubic-bezier(0.16, 1, 0.3, 1)",
                fill: "forwards"
            }
        );
    }

    setTimeout(() => {
        container.innerHTML = "";
    }, 1200);
}

function flipTarotCard(cardElement) {
    if (!cardElement || cardElement.classList.contains("flipped")) return;

    cardElement.style.transform = "";
    cardElement.classList.add("flipped");
    openedCardsCount++;

    const fog = cardElement.querySelector(".card-object__fog");
    if (fog) {
        fog.classList.add("active");
        setTimeout(() => fog.classList.remove("active"), 650);
    }
    spawnCardSparks(cardElement);

    const slot = cardElement.closest(".div-slot");
    if (slot) {
        const meta = slot.querySelector(".div-slot__meta");
        if (meta) {
            setTimeout(() => meta.classList.add("is-revealed"), 320);
        }
    }

    const totalCards = document.querySelectorAll(".div-tarot-card").length;
    const counterText = document.getElementById("flipCounter");

    if (counterText) {
        if (openedCardsCount < totalCards) {
            counterText.textContent = `Открыто ${openedCardsCount} из ${totalCards} — нажми на следующую карту`;
        } else {
            counterText.textContent = "Все карты открыты";
            revealAiInterpretation();
        }
    }
}

function revealAiInterpretation() {
    const panel = document.getElementById("oraclePredictionPanel");
    if (!panel) return;

    const textContainer = panel.querySelector(".div-answer__text");
    const fullText = textContainer ? textContainer.textContent.trim() : "";

    setTimeout(() => {
        panel.style.display = "block";
        requestAnimationFrame(() => {
            panel.classList.add("is-visible");
            panel.scrollIntoView({ behavior: "smooth", block: "nearest" });
        });

        if (textContainer && fullText.length > 0) {
            textContainer.textContent = "";
            const words = fullText.split(" ");
            let index = 0;

            const typeInterval = setInterval(() => {
                if (index < words.length) {
                    textContainer.textContent += (index === 0 ? "" : " ") + words[index];
                    index++;
                } else {
                    clearInterval(typeInterval);
                }
            }, 20);
        }
    }, 450);
}

document.addEventListener("DOMContentLoaded", () => {
    const sphereLabels = {
        LOVE: "Любовь",
        CAREER: "Карьера",
        HEALTH: "Здоровье",
        FINANCE: "Финансы",
        OTHER: "Другое"
    };

    // 1. Интерактивный веер карт справа реагирует на выбор
    const fanDeck = document.getElementById("fanDeck");
    const fanMainLabel = document.getElementById("fanMainLabel");
    const fanModeCaption = document.getElementById("fanModeCaption");
    const fanSphereCaption = document.getElementById("fanSphereCaption");

    const updatePreviewStage = () => {
        const selectedCount = document.querySelector('input[name="cardCount"]:checked');
        const selectedSphere = document.querySelector('input[name="sphereType"]:checked');

        if (fanDeck && selectedCount) {
            const count = selectedCount.value;
            fanDeck.setAttribute("data-count", count);
            if (fanMainLabel) {
                fanMainLabel.textContent = count === "3" ? "Настоящее" : "Ответ аркана";
            }
            if (fanModeCaption) {
                fanModeCaption.textContent =
                    count === "3"
                        ? "Глубокий расклад · Прошлое / Настоящее / Будущее"
                        : "Быстрый ответ · 1 карта";
            }
        }

        if (fanSphereCaption && selectedSphere) {
            const name = sphereLabels[selectedSphere.value] || selectedSphere.value;
            fanSphereCaption.textContent = `Сфера: ${name}`;
        }
    };

    document.querySelectorAll('input[name="cardCount"], input[name="sphereType"]').forEach((input) => {
        input.addEventListener("change", updatePreviewStage);
    });
    updatePreviewStage();

    // Параллакс веера при движении курсора
    const fanStage = document.getElementById("interactiveFanStage");
    if (fanStage && fanDeck) {
        fanStage.addEventListener("mousemove", (e) => {
            const rect = fanStage.getBoundingClientRect();
            const x = (e.clientX - rect.left) / rect.width - 0.5;
            const y = (e.clientY - rect.top) / rect.height - 0.5;
            fanDeck.style.transform = `rotateY(${x * 16}deg) rotateX(${-y * 12}deg)`;
        });

        fanStage.addEventListener("mouseleave", () => {
            fanDeck.style.transform = "";
        });
    }

    // 2. Авто-высота поля ввода и счётчик символов
    const textarea = document.getElementById("userQuestionInput");
    const charCounter = document.getElementById("charCounter");

    if (textarea) {
        const handleInput = () => {
            textarea.style.height = "auto";
            textarea.style.height = `${Math.min(textarea.scrollHeight, 260)}px`;
            if (charCounter) {
                charCounter.textContent = textarea.value.length > 0 ? `${textarea.value.length} симв.` : "";
            }
        };
        textarea.addEventListener("input", handleInput);
        handleInput();
    }

    // 3. Отправка формы
    const form = document.getElementById("divinationForm");
    const loader = document.getElementById("divinationLoader");

    if (form && loader) {
        form.addEventListener("submit", (e) => {
            if (textarea && textarea.value.trim().length < 2) {
                e.preventDefault();
                textarea.focus();
                return;
            }
            loader.classList.add("active");
        });
    }

    // 4. Перевод тега сферы на экране результата
    const resultBadge = document.getElementById("resultSphereBadge");
    if (resultBadge) {
        const key = resultBadge.textContent.trim().toUpperCase();
        if (sphereLabels[key]) {
            resultBadge.textContent = sphereLabels[key];
        }
    }
});