document.addEventListener("DOMContentLoaded", () => {

    /* =====================================================
       THEME
       ===================================================== */

    const themeButton = document.getElementById("themeBtn");
    const body = document.body;

    const applyTheme = (theme) => {
        if (theme === "light") {
            body.classList.add("light-theme");
        } else {
            body.classList.remove("light-theme");
        }
        localStorage.setItem("fate-theme", theme);
    };

    const savedTheme = localStorage.getItem("fate-theme") || "dark";
    applyTheme(savedTheme);

    if (themeButton) {
        themeButton.addEventListener("click", () => {
            const nextTheme = body.classList.contains("light-theme")
                ? "dark"
                : "light";

            applyTheme(nextTheme);
        });
    }

    /* =====================================================
       CURRENT DATE
       ===================================================== */

    const dateElement = document.getElementById("currentDateStr");

    if (dateElement) {
        const now = new Date();

        const formatter = new Intl.DateTimeFormat("ru-RU", {
            day: "numeric",
            month: "long",
            year: "numeric"
        });

        dateElement.textContent = formatter.format(now);
    }

    /* =====================================================
       TAROT CARD
       ===================================================== */

    const tarotStage = document.getElementById("tarotStage");
    const flipHint = document.getElementById("flipHint");
    const cardFog = document.getElementById("cardFog");
    const particlesContainer = document.getElementById("particlesContainer");
    const predictionPanel = document.getElementById("predictionPanel");

    const createSparks = () => {
        if (!particlesContainer) return;

        particlesContainer.innerHTML = "";

        for (let i = 0; i < 26; i++) {
            const spark = document.createElement("span");
            spark.classList.add("spark");

            const size = 2 + Math.random() * 5;
            const angle = Math.random() * Math.PI * 2;
            const distance = 60 + Math.random() * 130;

            spark.style.width = `${size}px`;
            spark.style.height = `${size}px`;
            spark.style.left = "50%";
            spark.style.top = "50%";
            spark.style.opacity = "1";

            particlesContainer.appendChild(spark);

            spark.animate(
                [
                    {
                        transform: `translate(-50%, -50%) translate(0, 0) scale(1)`,
                        opacity: 1
                    },
                    {
                        transform: `translate(-50%, -50%) translate(
                            ${Math.cos(angle) * distance}px,
                            ${Math.sin(angle) * distance}px
                        ) scale(0)`,
                        opacity: 0
                    }
                ],
                {
                    duration: 700 + Math.random() * 500,
                    easing: "cubic-bezier(0.16, 1, 0.3, 1)",
                    fill: "forwards"
                }
            );
        }

        setTimeout(() => {
            particlesContainer.innerHTML = "";
        }, 1300);
    };

    if (tarotStage) {
        tarotStage.addEventListener("click", () => {
            tarotStage.classList.toggle("flipped");

            if (cardFog) {
                cardFog.classList.add("active");

                setTimeout(() => {
                    cardFog.classList.remove("active");
                }, 650);
            }

            createSparks();

            if (flipHint) {
                flipHint.style.opacity = "0";
            }

            if (predictionPanel) {
                setTimeout(() => {
                    predictionPanel.style.display = "block";

                    requestAnimationFrame(() => {
                        predictionPanel.classList.add("show-text");
                    });
                }, 550);
            }
        });
    }

    /* =====================================================
       ZODIAC
       ===================================================== */

    const zodiacCards = document.querySelectorAll(".zodiac-card");
    const horoscopeArea = document.getElementById("horoscopeTextArea");
    const horoscopeBubble = document.getElementById("horoscopeBubble");

    zodiacCards.forEach((card) => {
        card.addEventListener("click", () => {
            const sign = card.dataset.sign;
            const prediction = card.dataset.prediction;

            zodiacCards.forEach((item) => {
                item.classList.remove("is-selected");
            });

            card.classList.add("is-selected");

            if (!horoscopeArea || !horoscopeBubble) return;

            horoscopeArea.style.display = "block";

            horoscopeBubble.style.opacity = "0";
            horoscopeBubble.style.transform = "translateY(8px)";

            setTimeout(() => {
                horoscopeBubble.textContent = prediction
                    ? prediction
                    : "Что-то пошло не так. Попробуй выбрать другой знак.";

                horoscopeBubble.style.opacity = "1";
                horoscopeBubble.style.transform = "translateY(0)";

                horoscopeArea.classList.add("show-horoscope");

                horoscopeArea.scrollIntoView({
                    behavior: "smooth",
                    block: "center"
                });
            }, 180);
        });
    });

    /* =====================================================
       PRIVACY MODAL
       ===================================================== */

    const privacyTrigger = document.getElementById("privacyTrigger");
    const privacyModal = document.getElementById("privacyModal");
    const closePrivacyModal = document.getElementById("closePrivacyModal");

    if (privacyTrigger && privacyModal) {
        privacyTrigger.addEventListener("click", () => {
            privacyModal.classList.add("active");
        });
    }

    if (closePrivacyModal && privacyModal) {
        closePrivacyModal.addEventListener("click", () => {
            privacyModal.classList.remove("active");
        });
    }

    if (privacyModal) {
        privacyModal.addEventListener("click", (event) => {
            if (event.target === privacyModal) {
                privacyModal.classList.remove("active");
            }
        });
    }

    document.addEventListener("keydown", (event) => {
        if (
            event.key === "Escape" &&
            privacyModal &&
            privacyModal.classList.contains("active")
        ) {
            privacyModal.classList.remove("active");
        }
    });

    /* =====================================================
       AVATAR FALLBACK
       ===================================================== */

    const avatarImage = document.getElementById("navbarAvatarImg");
    const avatarFrame = document.getElementById("avatarFrame");

    if (avatarImage && avatarFrame) {
        avatarImage.addEventListener("error", () => {
            avatarFrame.classList.add("show-placeholder");
        });

        if (!avatarImage.getAttribute("src")) {
            avatarFrame.classList.add("show-placeholder");
        }
    }

    /* =====================================================
       STARFIELD
       ===================================================== */

    const starLayers = [
        document.getElementById("leftStarsLayer"),
        document.getElementById("rightStarsLayer")
    ];

    starLayers.forEach((layer, layerIndex) => {
        if (!layer) return;

        const starCount = 26;

        for (let i = 0; i < starCount; i++) {
            const star = document.createElement("div");
            star.classList.add("bg-star");

            const size = 1 + Math.random() * 2.4;

            star.style.width = `${size}px`;
            star.style.height = `${size}px`;
            star.style.left = `${Math.random() * 100}%`;
            star.style.top = `${Math.random() * 100}%`;
            star.style.animationDelay = `${Math.random() * 5}s`;
            star.style.animationDuration = `${3 + Math.random() * 4}s`;

            if (layerIndex === 1) {
                star.style.animationName = "starPulseAlt";
            }

            layer.appendChild(star);
        }
    });

    const createAmbientStars = () => {
        const bg = document.querySelector(".bg");
        if (!bg) return;

        const starField = document.createElement("div");
        starField.classList.add("bg__starfield");

        for (let i = 0; i < 90; i++) {
            const star = document.createElement("span");
            star.classList.add("bg-star");

            const size = 1 + Math.random() * 2.6;

            star.style.width = `${size}px`;
            star.style.height = `${size}px`;
            star.style.left = `${Math.random() * 100}%`;
            star.style.top = `${Math.random() * 100}%`;
            star.style.animationDelay = `${Math.random() * 6}s`;
            star.style.animationDuration = `${2.5 + Math.random() * 5}s`;

            if (Math.random() > 0.75) {
                star.classList.add("bg-star--gold");
            }

            starField.appendChild(star);
        }

        bg.appendChild(starField);
    };

    createAmbientStars();

    /* =====================================================
       START BUTTON
       ===================================================== */

    const startButton = document.getElementById("startDivinationBtn");

    if (startButton) {
        startButton.addEventListener("click", () => {
            const target = startButton.dataset.url;

            if (target) {
                window.location.href = target;
            }
        });
    }
    if ("serviceWorker" in navigator) {
        window.addEventListener("load", () => {
            navigator.serviceWorker.register("/sw.js").catch(() => null);
        });
    }

});