document.addEventListener("DOMContentLoaded", () => {
    const csrfMeta = document.querySelector('meta[name="_csrf"]');
    const csrfHeaderMeta = document.querySelector('meta[name="_csrf_header"]');
    const csrfToken = csrfMeta ? csrfMeta.getAttribute("content") : "";
    const csrfHeader = csrfHeaderMeta ? csrfHeaderMeta.getAttribute("content") : "";

    const buildHeaders = (isJson) => {
        const headers = {};
        if (isJson) {
            headers["Content-Type"] = "application/json";
        }
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }
        return headers;
    };

    // =========================================================
    // 1. ВСПЛЫВАЮЩЕЕ УВЕДОМЛЕНИЕ (TOAST)
    // =========================================================
    const showToast = (message) => {
        const toast = document.getElementById("fateToast");
        if (!toast) return;
        toast.textContent = message;
        toast.classList.add("show");
        setTimeout(() => {
            toast.classList.remove("show");
        }, 3200);
    };

    // =========================================================
    // 2. ПЕРЕКЛЮЧЕНИЕ ВКЛАДОК: ВЕСЬ ЭФИР / МОИ ПОДПИСКИ
    // =========================================================
    const feedTabs = document.querySelectorAll(".chronicle-tab");
    const entries = document.querySelectorAll(".thread-entry");
    const emptyFollowing = document.getElementById("emptyFollowingState");

    feedTabs.forEach((tab) => {
        tab.addEventListener("click", () => {
            feedTabs.forEach((t) => t.classList.remove("is-active"));
            tab.classList.add("is-active");

            const filter = tab.getAttribute("data-feed-filter");
            let visible = 0;

            entries.forEach((entry) => {
                const isFollowing = entry.getAttribute("data-following") === "true";
                const show = filter === "all" || isFollowing;
                entry.classList.toggle("is-hidden", !show);
                if (show) visible++;
            });

            if (emptyFollowing) {
                emptyFollowing.style.display = filter === "following" && visible === 0 ? "block" : "none";
            }
        });
    });

    // =========================================================
    // 3. КОМПОЗЕР ПОСТА: СЧЁТЧИК СИМВОЛОВ И ПРЕВЬЮ КАРТИНКИ
    // =========================================================
    const postTextarea = document.getElementById("content");
    const postCharCount = document.getElementById("postCharCount");

    if (postTextarea) {
        const updateTextarea = () => {
            postTextarea.style.height = "auto";
            postTextarea.style.height = Math.min(postTextarea.scrollHeight, 260) + "px";
            if (postCharCount) {
                postCharCount.textContent = postTextarea.value.length + " / 1200";
            }
        };
        postTextarea.addEventListener("input", updateTextarea);
        updateTextarea();
    }

    const triggerImageBtn = document.getElementById("triggerImageBtn");
    const postImageInput = document.getElementById("postImageInput");
    const imagePreviewBox = document.getElementById("imagePreviewBox");
    const imagePreviewImg = document.getElementById("imagePreviewImg");
    const removeImageBtn = document.getElementById("removeImageBtn");

    if (triggerImageBtn && postImageInput) {
        triggerImageBtn.addEventListener("click", () => {
            postImageInput.click();
        });

        postImageInput.addEventListener("change", () => {
            const file = postImageInput.files && postImageInput.files[0];
            if (!file) return;

            if (file.size > 8 * 1024 * 1024) {
                showToast("Файл слишком большой (максимум 8 МБ)");
                postImageInput.value = "";
                return;
            }

            const reader = new FileReader();
            reader.onload = (e) => {
                if (imagePreviewImg && e.target) {
                    imagePreviewImg.src = String(e.target.result);
                }
                if (imagePreviewBox) {
                    imagePreviewBox.style.display = "inline-block";
                }
            };
            reader.readAsDataURL(file);
        });
    }

    if (removeImageBtn) {
        removeImageBtn.addEventListener("click", () => {
            if (postImageInput) postImageInput.value = "";
            if (imagePreviewImg) imagePreviewImg.src = "";
            if (imagePreviewBox) imagePreviewBox.style.display = "none";
        });
    }

    // =========================================================
    // 4. ОТПРАВКА КОММЕНТАРИЕВ (КЛИК И ENTER)
    // =========================================================
    const submitComment = (composer) => {
        const entry = composer.closest(".thread-entry");
        if (!entry) return;

        const inputField = composer.querySelector(".reply-composer__input");
        const postId = entry.id.replace("post-", "");
        const commentsFlow = document.getElementById("comments-flow-" + postId);
        const counterEl = entry.querySelector(".replies-counter");

        if (!inputField || !inputField.value.trim()) return;
        const text = inputField.value.trim();

        fetch("/api/divination/comments/add/" + postId, {
            method: "POST",
            headers: buildHeaders(true),
            body: JSON.stringify({ content: text })
        })
            .then((res) => res.json())
            .then((comment) => {
                if (commentsFlow) {
                    const node = document.createElement("div");
                    node.className = "reply-node";

                    const avatarImg = document.createElement("img");
                    avatarImg.className = "reply-node__avatar";
                    avatarImg.alt = "Аватар";
                    avatarImg.src = "/images/" + (comment.authorAvatarPath || "defavatar.png");

                    const bodyDiv = document.createElement("div");
                    bodyDiv.className = "reply-node__body";

                    const authorSpan = document.createElement("span");
                    authorSpan.className = "reply-node__author";
                    authorSpan.textContent = comment.authorName || "Искатель";

                    const textP = document.createElement("p");
                    textP.className = "reply-node__text";
                    textP.textContent = comment.content || "";

                    bodyDiv.appendChild(authorSpan);
                    bodyDiv.appendChild(textP);
                    node.appendChild(avatarImg);
                    node.appendChild(bodyDiv);
                    commentsFlow.appendChild(node);

                    if (counterEl) {
                        counterEl.textContent = String(commentsFlow.querySelectorAll(".reply-node").length);
                    }
                }
                inputField.value = "";
            })
            .catch((err) => console.error("Ошибка отправки отклика:", err));
    };

    document.querySelectorAll(".comment-send-submit").forEach((btn) => {
        btn.addEventListener("click", (e) => {
            const composer = e.target.closest(".reply-composer");
            if (composer) submitComment(composer);
        });
    });

    document.querySelectorAll(".reply-composer__input").forEach((input) => {
        input.addEventListener("keydown", (e) => {
            if (e.key === "Enter") {
                e.preventDefault();
                const composer = e.target.closest(".reply-composer");
                if (composer) submitComment(composer);
            }
        });
    });

    // =========================================================
    // 5. МЕНЮ ДЕЙСТВИЙ ПОСТА И ОКНО ЖАЛОБЫ
    // =========================================================
    document.addEventListener("click", (e) => {
        const trigger = e.target.closest(".entry-menu__trigger");
        document.querySelectorAll(".entry-menu.is-open").forEach((menu) => {
            if (!trigger || !menu.contains(trigger)) {
                menu.classList.remove("is-open");
            }
        });
        if (trigger) {
            const parentMenu = trigger.closest(".entry-menu");
            if (parentMenu) {
                parentMenu.classList.toggle("is-open");
            }
        }
    });

    const reportOverlay = document.getElementById("reportModalOverlay");
    const closeReportBtn = document.getElementById("closeReportBtn");
    const cancelReportBtn = document.getElementById("cancelReportBtn");
    const reportForm = document.getElementById("reportForm");

    const closeReportModal = () => {
        if (reportOverlay) {
            reportOverlay.classList.remove("visible");
        }
    };

    if (closeReportBtn) closeReportBtn.addEventListener("click", closeReportModal);
    if (cancelReportBtn) cancelReportBtn.addEventListener("click", closeReportModal);
    if (reportOverlay) {
        reportOverlay.addEventListener("click", (e) => {
            if (e.target === reportOverlay) closeReportModal();
        });
    }

    if (reportForm) {
        reportForm.addEventListener("submit", (e) => {
            e.preventDefault();
            const postIdInput = document.getElementById("reportPostId");
            const authorIdInput = document.getElementById("reportAuthorId");
            const reasonInput = reportForm.querySelector('input[name="reason"]:checked');
            const detailsInput = document.getElementById("reportComment");

            const payload = {
                postId: postIdInput ? postIdInput.value : "",
                authorId: authorIdInput ? authorIdInput.value : "",
                reason: reasonInput ? reasonInput.value : "OTHER",
                details: detailsInput ? detailsInput.value : ""
            };

            fetch("/api/divination/reports/create", {
                method: "POST",
                headers: buildHeaders(true),
                body: JSON.stringify(payload)
            })
                .catch(() => null)
                .finally(() => {
                    closeReportModal();
                    reportForm.reset();
                    showToast("Жалоба зафиксирована и передана администраторам");
                });
        });
    }
// =========================================================
// 6. LIGHTBOX ДЛЯ ПРОСМОТРА КАРТИНОК ИЗ ПОСТОВ
// =========================================================
    const lightbox = document.getElementById("imageLightbox");
    const lightboxImg = document.getElementById("lightboxImg");
    const closeLightboxBtn = document.getElementById("closeLightboxBtn");
    document.addEventListener("click", (e) => {
        const img = e.target.closest(".lightbox-trigger");
        if (img && lightbox && lightboxImg) {
            lightboxImg.src = img.getAttribute("src") || "";
            lightbox.classList.add("visible");
        }
    });
    const closeLightbox = () => {
        if (lightbox) {
            lightbox.classList.remove("visible");
        }
    };
    if (closeLightboxBtn) closeLightboxBtn.addEventListener("click", closeLightbox);
    if (lightbox) {
        lightbox.addEventListener("click", (e) => {
            if (e.target === lightbox) closeLightbox();
        });
    }
    document.addEventListener("keydown", (e) => {
        if (e.key === "Escape") {
            closeReportModal();
            closeLightbox();
        }
    });
});
// =========================================================
// ГЛОБАЛЬНЫЕ ОБРАБОТЧИКИ ДЛЯ INLINE ONCLICK В HTML
// =========================================================
window.toggleRepliesDrawer = function (btn) {
    const entry = btn.closest(".thread-entry");
    if (!entry) return;
    const replies = entry.querySelector(".thread-replies");
    if (replies) {
        const isClosed = replies.classList.toggle("is-collapsed");
        btn.classList.toggle("is-collapsed", isClosed);
    }
};

window.openReportModal = function (btn) {
    const postId = btn.getAttribute("data-post-id") || "";
    const authorId = btn.getAttribute("data-author-id") || "";
    const authorName = btn.getAttribute("data-author-name") || "пользователя";
    const nameEl = document.getElementById("reportTargetName");
    const postInput = document.getElementById("reportPostId");
    const authorInput = document.getElementById("reportAuthorId");
    const overlay = document.getElementById("reportModalOverlay");
    if (nameEl) nameEl.textContent = authorName;
    if (postInput) postInput.value = postId;
    if (authorInput) authorInput.value = authorId;
    if (overlay) overlay.classList.add("visible");
};
window.toggleLike = function (postId, btnElement) {
    fetch("/api/divination/likes/toggle/" + postId, { method: "POST" })
        .then((res) => res.json())
        .then((data) => {
            if (!btnElement) return;
            const countSpan = btnElement.querySelector(".like-count-value");
            if (countSpan) countSpan.innerText = data.likesCount;
            btnElement.classList.toggle("is-liked", Boolean(data.liked));
        })
        .catch((err) => console.error("Ошибка лайка:", err));
};
window.sendShare = function (postId, btnElement) {
    fetch("/api/divination/shares/add/" + postId, { method: "POST" })
        .then((res) => res.json())
        .then((data) => {
            if (!btnElement) return;
            const shareSpan = btnElement.querySelector(".share-count-value");
            if (shareSpan) shareSpan.innerText = data.sharesCount;
            btnElement.classList.toggle("is-shared", data.sharesCount > 0);
        })
        .catch((err) => console.error("Ошибка репоста:", err));
};
window.toggleFollow = function (authorId, btnElement) {
    fetch("/api/divination/users/follow/" + authorId, { method: "POST" })
        .then((res) => res.json())
        .then((data) => {
            if (!btnElement) return;
            const entry = btnElement.closest(".thread-entry");
            if (data.followed) {
                btnElement.innerText = "В подписках";
                btnElement.classList.add("is-following");
                if (entry) entry.setAttribute("data-following", "true");
            } else {
                btnElement.innerText = "Читать";
                btnElement.classList.remove("is-following");
                if (entry) entry.setAttribute("data-following", "false");
            }
        })
        .catch((err) => console.error("Ошибка подписки:", err));
};
window.hideAuthor = function (authorId) {
    fetch("/api/divination/users/hide/" + authorId, { method: "POST" })
        .then((res) => res.json())
        .then((data) => {
            if (data.hidden) {
                const targetHref = "/profile?id=" + authorId;
                document.querySelectorAll(".thread-entry").forEach((card) => {
                    const links = card.querySelectorAll("a");
                    let matchesAuthor = false;
                    links.forEach((link) => {
                        const href = link.getAttribute("href") || "";
                        if (href.indexOf(targetHref) !== -1) {
                            matchesAuthor = true;
                        }
                    });
                    if (matchesAuthor) {
                        card.style.transition = "opacity 0.35s ease, transform 0.35s ease";
                        card.style.opacity = "0";
                        card.style.transform = "translateX(-12px)";
                        setTimeout(() => {
                            if (card.parentNode) {
                                card.parentNode.removeChild(card);
                            }
                        }, 350);
                    }
                });
            }
        })
        .catch((err) => console.error("Ошибка скрытия автора:", err));
};