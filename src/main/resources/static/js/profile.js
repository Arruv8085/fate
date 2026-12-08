document.addEventListener("DOMContentLoaded", () => {
    const csrfMeta = document.querySelector('meta[name="_csrf"]');
    const csrfHeaderMeta = document.querySelector('meta[name="_csrf_header"]');
    const csrfToken = csrfMeta ? csrfMeta.getAttribute("content") : "";
    const csrfHeader = csrfHeaderMeta ? csrfHeaderMeta.getAttribute("content") : "";

    const buildHeaders = (isJson) => {
        const headers = {};
        if (isJson) headers["Content-Type"] = "application/json";
        if (csrfToken && csrfHeader) headers[csrfHeader] = csrfToken;
        return headers;
    };

    // =========================================================
    // 1. ПЕРЕКЛЮЧЕНИЕ ВКЛАДОК: СТЕНА / РЕПОСТЫ / ИСТОРИЯ ГАДАНИЙ
    // =========================================================
    const tabMap = [
        { btnId: "showWallBtn", paneId: "tab-wall" },
        { btnId: "showRepostsBtn", paneId: "tab-reposts" },
        { btnId: "showHistoryBtn", paneId: "tab-history" }
    ];

    tabMap.forEach(({ btnId, paneId }) => {
        const btn = document.getElementById(btnId);
        if (!btn) return;

        btn.addEventListener("click", () => {
            tabMap.forEach((item) => {
                const b = document.getElementById(item.btnId);
                const p = document.getElementById(item.paneId);
                if (b) b.classList.remove("active-tab");
                if (p) p.classList.remove("active-block");
            });

            btn.classList.add("active-tab");
            const targetPane = document.getElementById(paneId);
            if (targetPane) targetPane.classList.add("active-block");
        });
    });

    // =========================================================
    // 2. СМЕНА АВАТАРА ИЗ ГАЛЕРЕИ (7 ЗВЁЗДНЫХ ЛИКОВ)
    // =========================================================
    const avatarZoneBtn = document.getElementById("profileAvatarZoneBtn");
    const avatarModal = document.getElementById("avatarModal");
    const closeAvatarModalBtn = document.getElementById("closeAvatarModalBtn");
    const confirmAvatarBtn = document.getElementById("confirmAvatarBtn");
    const avatarItems = document.querySelectorAll(".selectable-avatar-item");
    let selectedAvatarPath = "";

    if (avatarZoneBtn && avatarModal && avatarZoneBtn.classList.contains("is-editable")) {
        avatarZoneBtn.addEventListener("click", () => {
            avatarModal.style.display = "flex";
        });
    }

    const closeAvatarModal = () => {
        if (avatarModal) avatarModal.style.display = "none";
    };

    if (closeAvatarModalBtn) closeAvatarModalBtn.addEventListener("click", closeAvatarModal);
    if (avatarModal) {
        avatarModal.addEventListener("click", (e) => {
            if (e.target === avatarModal) closeAvatarModal();
        });
    }

    avatarItems.forEach((item) => {
        item.addEventListener("click", () => {
            avatarItems.forEach((el) => el.classList.remove("selected-avatar"));
            item.classList.add("selected-avatar");
            selectedAvatarPath = item.getAttribute("data-avatar-name") || "";
        });
    });

    if (confirmAvatarBtn) {
        confirmAvatarBtn.addEventListener("click", () => {
            if (!selectedAvatarPath) {
                closeAvatarModal();
                return;
            }

            fetch("/api/divination/profile/update-avatar", {
                method: "POST",
                headers: buildHeaders(true),
                body: JSON.stringify({ avatarName: selectedAvatarPath })
            })
                .then((res) => {
                    if (!res.ok) {
                        throw new Error("Не удалось сохранить аватар");
                    }
                    return res.json();
                })
                .then((data) => {
                    const savedPath = data.avatarPath || selectedAvatarPath;
                    const newSrc = "/images/" + savedPath;
                    const pageImg = document.getElementById("profilePageAvatarImg");
                    const navImg = document.getElementById("navbarAvatarImg");
                    if (pageImg) pageImg.src = newSrc;
                    if (navImg) navImg.src = newSrc;
                    closeAvatarModal();
                })
                .catch((err) => console.error("Ошибка смены аватара:", err));
        });
    }


    // =========================================================
    // 3. МОДАЛЬНОЕ ОКНО ПОЛНОГО ПОСЛАНИЯ СУДЬБЫ (ИСТОРИЯ ГАДАНИЙ)
    // =========================================================
    const predictionModal = document.getElementById("predictionModal");
    const modalPredictionText = document.getElementById("modalPredictionText");
    const closeModalBtn = document.getElementById("closeModalBtn");

    document.querySelectorAll(".history-item").forEach((item) => {
        item.addEventListener("click", () => {
            const text = item.getAttribute("data-full-prediction") || "Послание звёзд недоступно.";
            if (modalPredictionText) modalPredictionText.textContent = text;
            if (predictionModal) predictionModal.style.display = "flex";
        });
    });

    const closePredictionModal = () => {
        if (predictionModal) predictionModal.style.display = "none";
    };

    if (closeModalBtn) closeModalBtn.addEventListener("click", closePredictionModal);
    if (predictionModal) {
        predictionModal.addEventListener("click", (e) => {
            if (e.target === predictionModal) closePredictionModal();
        });
    }

    // =========================================================
    // 4. ПОДПИСКА СО СТРАНИЦЫ ЧУЖОГО ПРОФИЛЯ
    // =========================================================
    const followBtn = document.querySelector(".instagram-follow-btn");
    if (followBtn) {
        followBtn.addEventListener("click", () => {
            const authorId = followBtn.getAttribute("data-author-id");
            if (!authorId) return;

            fetch("/api/divination/users/follow/" + authorId, {
                method: "POST",
                headers: buildHeaders(false)
            })
                .then((res) => res.json())
                .then((data) => {
                    if (data.followed) {
                        followBtn.textContent = "Вы подписаны";
                        followBtn.classList.add("following-active");
                    } else {
                        followBtn.textContent = "Подписаться";
                        followBtn.classList.remove("following-active");
                    }
                })
                .catch((err) => console.error("Ошибка подписки:", err));
        });
    }

    document.addEventListener("keydown", (e) => {
        if (e.key === "Escape") {
            closeAvatarModal();
            closePredictionModal();
        }
    });
});
