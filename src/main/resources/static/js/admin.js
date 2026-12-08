document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('.work-tab').forEach(btn => {
        btn.addEventListener('click', async () => {
            document.querySelectorAll('.work-tab').forEach(b => b.classList.remove('active'));
            document.querySelectorAll('.tab-panel').forEach(c => c.classList.remove('active'));
            btn.classList.add('active');
            document.getElementById(btn.dataset.tab).classList.add('active');

            if (btn.dataset.tab === 'aiTab') {
                await loadAiDiagnostics();
            } else if (btn.dataset.tab === 'reportsTab') {
                await loadReports();
            }
        });
    });

    let allUsers = [];
    let allPosts = [];
    let allReports = [];
    let allCards = [];
    let allAiLogs = null;
    let editingCard = null;
    let confirmCallback = null;

    function showAdminToast(message) {
        const toast = document.getElementById('adminToast');
        if (!toast) return;
        toast.textContent = message;
        toast.classList.add('show');
        setTimeout(() => {
            toast.classList.remove('show');
        }, 3000);
    }

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined && text !== null) node.textContent = text;
        return node;
    }

    function createBtn(text, variant, onClick) {
        const btn = el('button', 'admin-btn' + (variant ? ' admin-btn--' + variant : ''), text);
        btn.type = 'button';
        btn.addEventListener('click', onClick);
        return btn;
    }

    function showEmpty(container, message) {
        container.innerHTML = '';
        container.appendChild(el('div', 'data-empty', message));
    }

    function askConfirm(title, message, onConfirm) {
        document.getElementById('confirmTitle').textContent = title;
        document.getElementById('confirmMessage').textContent = message;
        confirmCallback = onConfirm;
        document.getElementById('confirmModal').style.display = 'flex';
    }

    window.closeConfirmModal = () => {
        document.getElementById('confirmModal').style.display = 'none';
        confirmCallback = null;
    };

    document.getElementById('confirmOkBtn').addEventListener('click', async () => {
        if (confirmCallback) {
            await confirmCallback();
        }
        closeConfirmModal();
    });

    // 1. Общая статистика и настройки ленты
    async function loadStats() {
        const res = await fetch('/api/admin/overview');
        if (res.ok) {
            const data = await res.json();
            document.getElementById('stat-users').textContent = data.totalUsers;
            document.getElementById('stat-posts').textContent = data.totalPosts;
            document.getElementById('stat-ai').textContent =
                data.aiAccuracyRate === 0 ? 'Офлайн' : data.aiAccuracyRate + '%';

            const openReports = data.openReportsCount ?? 0;
            document.getElementById('stat-reports').textContent = openReports;

            const badge = document.getElementById('reportsTabBadge');
            if (badge) {
                badge.textContent = String(openReports);
                badge.style.display = openReports > 0 ? 'inline-flex' : 'none';
            }

            if (data.maxPostLength) {
                document.getElementById('postLengthLimitInput').value = data.maxPostLength;
            }
        }
    }

    window.saveFeedSettings = async () => {
        const input = document.getElementById('postLengthLimitInput');
        const maxLength = Number(input.value);
        if (!maxLength || maxLength < 100 || maxLength > 10000) {
            showAdminToast('Укажите значение от 100 до 10 000 символов');
            return;
        }

        const btn = document.getElementById('savePostLimitBtn');
        btn.disabled = true;
        try {
            const res = await fetch('/api/admin/settings/feed', {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ maxPostLength: maxLength })
            });
            if (res.ok) {
                showAdminToast('Лимит длины поста сохранён (' + maxLength + ' симв.)');
            }
        } finally {
            btn.disabled = false;
        }
    };

    // 2. Пользователи
    async function loadUsers() {
        const container = document.getElementById('usersListContainer');
        try {
            const res = await fetch('/api/admin/users');
            if (!res.ok) {
                showEmpty(container, 'Ошибка загрузки пользователей');
                return;
            }
            allUsers = await res.json();
            renderUsers(allUsers);
        } catch (e) {
            showEmpty(container, 'Ошибка загрузки пользователей');
        }
    }

    function renderUsers(users) {
        const container = document.getElementById('usersListContainer');
        if (!users.length) {
            showEmpty(container, 'Пользователи не найдены');
            return;
        }
        container.innerHTML = '';

        users.forEach(u => {
            const row = el('div', 'data-row data-row--user');
            row.appendChild(el('span', 'data-id', '#' + u.id));
            row.appendChild(el('span', 'data-title', u.username));
            row.appendChild(el('span', 'data-muted', u.email));

            const roleWrap = el('div', 'data-cell');
            roleWrap.appendChild(el('span', u.role === 'ADMIN' ? 'tag tag-admin' : 'tag tag-user', u.role));
            row.appendChild(roleWrap);

            const statusWrap = el('div', 'data-cell');
            if (u.banned) {
                statusWrap.appendChild(el('span', 'tag tag-banned', 'Заблокирован'));
            } else if (u.verified) {
                statusWrap.appendChild(el('span', 'tag tag-active', 'Активен'));
            } else {
                statusWrap.appendChild(el('span', 'tag tag-user', 'Не подтвержден'));
            }
            row.appendChild(statusWrap);

            row.appendChild(el('span', 'data-muted', u.createdAt));

            const actions = el('div', 'data-actions');
            actions.appendChild(createBtn('Управление', 'gold', () => openUserModal(u.id)));
            row.appendChild(actions);

            container.appendChild(row);
        });
    }

    document.getElementById('userSearchInput').addEventListener('input', (e) => {
        const q = e.target.value.toLowerCase();
        renderUsers(allUsers.filter(u => u.username.toLowerCase().includes(q) || u.email.toLowerCase().includes(q)));
    });

    window.openUserModal = async (id) => {
        const modal = document.getElementById('userProfileModal');
        const body = document.getElementById('userProfileBody');
        body.innerHTML = '';
        body.appendChild(el('p', 'data-empty', 'Загрузка данных...'));
        modal.style.display = 'flex';

        const res = await fetch('/api/admin/users/' + id + '/details');
        if (res.ok) {
            const d = await res.json();
            body.innerHTML = '';

            const grid = el('div', 'profile-grid');
            const fields = [
                {label: 'ID / Логин', value: '#' + d.id + ' — ' + d.username},
                {label: 'Email', value: d.email},
                {label: 'Роль', value: d.role},
                {label: 'Дата регистрации', value: d.createdAt},
                {label: 'Статус почты', value: d.verified ? 'Подтверждена' : 'Не подтверждена'},
                {label: 'Блокировка', value: d.banned ? 'Заблокирован' : 'Нет'},
                {label: 'Постов / Комментариев', value: d.postsCount + ' / ' + d.commentsCount},
                {label: 'Подписчиков / Подписок', value: (d.followersCount ?? 0) + ' / ' + (d.followingCount ?? 0)},
                {label: 'Жалоб на пользователя', value: String(d.reportsReceivedCount ?? 0)},
                {label: 'Скрыт из ленты у', value: (d.hiddenByCount ?? 0) + ' польз.'}
            ];

            fields.forEach(item => {
                const box = el('div', 'profile-field');
                box.appendChild(el('span', 'field-label', item.label));
                box.appendChild(el('strong', 'field-val', item.value));
                grid.appendChild(box);
            });
            body.appendChild(grid);

            const row = el('div', 'modal-actions-row');
            const profileLink = el('a', 'admin-btn', 'Открыть профиль на сайте');
            profileLink.href = '/profile?id=' + d.id;
            profileLink.target = '_blank';
            row.appendChild(profileLink);

            row.appendChild(createBtn(d.banned ? 'Разблокировать' : 'Заблокировать', d.banned ? '' : 'danger', () => toggleBan(d.id)));
            row.appendChild(createBtn('Удалить аккаунт', 'danger', () => deleteUser(d.id)));

            body.appendChild(row);
        }
        };

    window.closeUserModal = () => {
        document.getElementById('userProfileModal').style.display = 'none';
    };

    window.toggleVerify = async (id) => {
        const res = await fetch('/api/admin/users/' + id + '/verify', { method: 'POST' });
        if (res.ok) {
            await loadUsers();
            await openUserModal(id);
        }
    };

    window.toggleBan = async (id) => {
        const res = await fetch('/api/admin/users/' + id + '/ban', { method: 'POST' });
        if (res.ok) {
            await loadUsers();
            await openUserModal(id);
        }
    };

    window.toggleRole = async (id) => {
        const res = await fetch('/api/admin/users/' + id + '/role', { method: 'POST' });
        if (res.ok) {
            await loadUsers();
            await openUserModal(id);
        }
    };
    window.deleteUser = (id) => {
        askConfirm('Удаление пользователя', 'Удалить эту учетную запись навсегда?', async () => {
            const res = await fetch('/api/admin/users/' + id, { method: 'DELETE' });
            if (res.ok) {
                closeUserModal();
                await loadUsers();
                await loadStats();
            }
        });
    };
// 3. Посты и комментарии
    async function loadPosts() {
        const res = await fetch('/api/admin/posts');
        if (res.ok) {
            allPosts = await res.json();
            renderPosts(allPosts);
        }
    }
    function renderPosts(posts) {
        const container = document.getElementById('postsListContainer');
        if (!posts.length) {
            showEmpty(container, 'Публикаций нет');
            return;
        }
        container.innerHTML = '';
        posts.forEach(p => {
            const row = el('div', 'data-row data-row--post');
            row.appendChild(el('span', 'data-id', '#' + p.id));
            row.appendChild(el('span', 'data-title', p.author));
            row.appendChild(el('div', 'data-text', p.content));
            row.appendChild(el('span', 'data-muted', p.createdAt));
            const actions = el('div', 'data-actions');
            actions.appendChild(createBtn('Комментарии (' + p.commentsCount + ')', 'gold', () => openCommentsModal(p.id)));
            actions.appendChild(createBtn('Удалить', 'danger', () => deletePost(p.id)));
            row.appendChild(actions);
            container.appendChild(row);
        });
    }
    document.getElementById('postSearchInput').addEventListener('input', (e) => {
        const q = e.target.value.toLowerCase();
        renderPosts(allPosts.filter(p => p.author.toLowerCase().includes(q) || p.content.toLowerCase().includes(q)));
    });
    window.openCommentsModal = async (postId) => {
        const modal = document.getElementById('commentsModal');
        const list = document.getElementById('modalCommentsList');
        document.getElementById('modalPostTitle').textContent = 'Комментарии к посту #' + postId;
        list.innerHTML = '';
        list.appendChild(el('div', 'data-empty', 'Загрузка...'));
        modal.style.display = 'flex';
        const res = await fetch('/api/admin/posts/' + postId + '/comments');
        if (res.ok) {
            const comments = await res.json();
            list.innerHTML = '';
            if (!comments.length) {
                list.appendChild(el('div', 'data-empty', 'Комментариев нет'));
                return;
            }
            comments.forEach(c => {
                const row = el('div', 'comment-row');
                const info = el('div', 'comment-row__info');
                const meta = el('div', 'comment-row__meta');
                meta.appendChild(el('strong', 'comment-row__author', c.author));
                meta.appendChild(el('span', 'comment-row__date', c.createdAt));
                info.appendChild(meta);
                info.appendChild(el('p', 'comment-row__text', c.content));
                row.appendChild(info);
                row.appendChild(createBtn('Удалить', 'danger', () => deleteComment(c.id, postId)));
                list.appendChild(row);
            });
        }
    };
    window.closeCommentsModal = () => {
        document.getElementById('commentsModal').style.display = 'none';
    };
    window.deleteComment = (commentId, postId) => {
        askConfirm('Удаление комментария', 'Удалить выбранный комментарий?', async () => {
            const res = await fetch('/api/admin/comments/' + commentId, { method: 'DELETE' });
            if (res.ok) {
                await openCommentsModal(postId);
                await loadPosts();
            }
        });
    };
    window.deletePost = (id) => {
        askConfirm('Удаление публикации', 'Удалить этот пост вместе со всеми комментариями?', async () => {
            await fetch('/api/admin/posts/' + id, { method: 'DELETE' });
            await loadPosts();
            await loadStats();
        });
    };
// 4. Жалобы из ленты
    const REASON_LABELS = {
        SPAM: 'Спам / реклама',
        HARASSMENT: 'Оскорбления',
        INAPPROPRIATE: 'Недопустимый контент',
        OTHER: 'Другое'
    };
    window.loadReports = async () => {
        const container = document.getElementById('reportsListContainer');
        try {
            const res = await fetch('/api/admin/reports');
            if (!res.ok) {
                showEmpty(container, 'Ошибка загрузки жалоб');
                return;
            }
            allReports = await res.json();
            filterAndRenderReports();
        } catch (e) {
            showEmpty(container, 'Ошибка загрузки жалоб');
        }
    };
    function filterAndRenderReports() {
        const q = document.getElementById('reportSearchInput').value.toLowerCase();
        const status = document.getElementById('reportStatusFilter').value;
        const filtered = allReports.filter(r => {
            const matchesStatus = status === 'ALL' || r.status === status;
            const matchesQuery =
                (r.targetAuthorName && r.targetAuthorName.toLowerCase().includes(q)) ||
                (r.reporterName && r.reporterName.toLowerCase().includes(q)) ||
                (r.details && r.details.toLowerCase().includes(q)) ||
                (r.postPreview && r.postPreview.toLowerCase().includes(q));
            return matchesStatus && matchesQuery;
        });
        renderReports(filtered);
    }
    function renderReports(reports) {
        const container = document.getElementById('reportsListContainer');
        if (!reports.length) {
            showEmpty(container, 'Жалоб по выбранному фильтру нет');
            return;
        }
        container.innerHTML = '';
        reports.forEach(r => {
            const row = el('div', 'data-row data-row--report');
            row.appendChild(el('span', 'data-id', '#' + r.id));
            row.appendChild(el('span', 'data-title', 'На: ' + (r.targetAuthorName || 'Неизвестно')));
            const reasonWrap = el('div', 'data-cell');
            reasonWrap.appendChild(el('span', 'report-reason-badge', REASON_LABELS[r.reason] || r.reason));
            row.appendChild(reasonWrap);
            row.appendChild(el('span', 'data-muted', 'От: ' + (r.reporterName || 'Аноним')));
            row.appendChild(el('div', 'data-text', r.details || r.postPreview || 'Без описания'));
            const statusWrap = el('div', 'data-cell');
            if (r.status === 'OPEN') {
                statusWrap.appendChild(el('span', 'tag tag-banned', 'Новая'));
            } else if (r.status === 'RESOLVED') {
                statusWrap.appendChild(el('span', 'tag tag-active', 'Меры приняты'));
            } else {
                statusWrap.appendChild(el('span', 'tag tag-user', 'Отклонена'));
            }
            row.appendChild(statusWrap);
            const actions = el('div', 'data-actions');
            actions.appendChild(createBtn('Разобрать', 'gold', () => openReportDetailModal(r.id)));
            row.appendChild(actions);
            container.appendChild(row);
        });
    }
    document.getElementById('reportSearchInput').addEventListener('input', filterAndRenderReports);
    document.getElementById('reportStatusFilter').addEventListener('change', filterAndRenderReports);
    window.openReportDetailModal = (reportId) => {
        const report = allReports.find(r => r.id === reportId);
        if (!report) return;
        document.getElementById('reportModalTitle').textContent = 'Жалоба #' + report.id;
        const body = document.getElementById('reportModalBody');
        body.innerHTML = '';
        const grid = el('div', 'profile-grid');
        grid.style.marginBottom = '16px';
        const metaFields = [
            { label: 'Нарушитель', value: report.targetAuthorName + ' (ID #' + report.targetAuthorId + ')' },
            { label: 'Отправитель жалобы', value: report.reporterName || 'Пользователь' },
            { label: 'Причина', value: REASON_LABELS[report.reason] || report.reason },
            { label: 'Дата обращения', value: report.createdAt || '—' }
        ];
        metaFields.forEach(item => {
            const box = el('div', 'profile-field');
            box.appendChild(el('span', 'field-label', item.label));
            box.appendChild(el('strong', 'field-val', item.value));
            grid.appendChild(box);
        });
        body.appendChild(grid);
        if (report.details) {
            const gComment = el('div', 'form-group');
            gComment.appendChild(el('label', 'form-label', 'Комментарий отправителя'));
            gComment.appendChild(el('div', 'log-detail-box', report.details));
            body.appendChild(gComment);
        }
        const gPost = el('div', 'form-group');
        gPost.appendChild(el('label', 'form-label', 'Текст публикации #' + (report.postId || '—')));
        gPost.appendChild(el('div', 'log-detail-box', report.postPreview || 'Публикация уже удалена'));
        body.appendChild(gPost);
        const actionsRow = el('div', 'modal-actions-row');
        if (report.postId) {
            actionsRow.appendChild(createBtn('Удалить пост и закрыть жалобу', 'danger', async () => {
                await fetch('/api/admin/reports/' + report.id + '/resolve-delete-post', { method: 'POST' });
                closeReportDetailModal();
                await loadReports();
                await loadPosts();
                await loadStats();
                showAdminToast('Пост удалён, жалоба закрыта');
            }));
        }
        if (report.targetAuthorId) {
            actionsRow.appendChild(createBtn('Заблокировать автора', 'danger', async () => {
                await fetch('/api/admin/reports/' + report.id + '/resolve-ban-user', { method: 'POST' });
                closeReportDetailModal();
                await loadReports();
                await loadUsers();
                await loadStats();
                showAdminToast('Пользователь заблокирован');
            }));
        }
        actionsRow.appendChild(createBtn('Отклонить жалобу', '', async () => {
            await fetch('/api/admin/reports/' + report.id + '/dismiss', { method: 'POST' });
            closeReportDetailModal();
            await loadReports();
            await loadStats();
            showAdminToast('Жалоба отклонена');
        }));
        body.appendChild(actionsRow);
        document.getElementById('reportDetailModal').style.display = 'flex';
    };
    window.closeReportDetailModal = () => {
        document.getElementById('reportDetailModal').style.display = 'none';
    };
// 5. Справочник карт
    async function loadCards() {
        const res = await fetch('/api/admin/cards');
        if (res.ok) {
            allCards = await res.json();
            renderCards(allCards);
        }
    }
    function renderCards(cards) {
        const container = document.getElementById('cardsListContainer');
        if (!cards.length) {
            showEmpty(container, 'Карты не найдены');
            return;
        }
        container.innerHTML = '';
        cards.forEach(c => {
            const row = el('div', 'data-row data-row--card');
            row.appendChild(el('span', 'data-id', '#' + c.id));
            row.appendChild(el('span', 'data-title', c.nameRu));
            row.appendChild(el('span', 'data-text', c.arcanaType));
            row.appendChild(el('span', 'data-muted', c.imagePath));
            const actions = el('div', 'data-actions');
            actions.appendChild(createBtn('Редактировать', 'gold', () => openCardModal(c.id)));
            row.appendChild(actions);
            container.appendChild(row);
        });
    }
// 6. Статистика и журнал AI
    window.loadAiDiagnostics = async () => {
        const res = await fetch('/api/admin/ai/stats');
        if (!res.ok) return;
        const data = await res.json();
        document.getElementById('ai-total').textContent = data.totalRequests;
        document.getElementById('ai-success').textContent = data.successfulRequests;
        document.getElementById('ai-failed').textContent = data.failedRequests;
        document.getElementById('ai-latency').textContent = data.avgLatencyMs + ' мс';
        document.getElementById('ai-model-name').textContent = data.model || '—';
        document.getElementById('ai-endpoint-url').textContent = data.endpoint || '—';
        document.getElementById('ai-cache-size').textContent = data.zodiacCacheSize ?? 0;
        document.getElementById('stat-ai').textContent =
            data.successRate === 0 && data.totalRequests > 0 ? 'Офлайн' : data.successRate + '%';
        allAiLogs = data.logs || [];
        filterAndRenderAiLogs();
    };
    function filterAndRenderAiLogs() {
        const logs = allAiLogs || [];
        const q = document.getElementById('aiLogSearchInput').value.toLowerCase();
        const statusFilter = document.getElementById('aiStatusFilter').value;
        const filtered = logs.filter(item => {
            const matchesStatus = statusFilter === 'ALL' || item.status === statusFilter;
            const matchesQuery =
                (item.source && item.source.toLowerCase().includes(q)) ||
                (item.promptPreview && item.promptPreview.toLowerCase().includes(q)) ||
                (item.details && item.details.toLowerCase().includes(q));
            return matchesStatus && matchesQuery;
        });
        renderAiLogs(filtered);
    }
    function renderAiLogs(logs) {
        const container = document.getElementById('aiLogsListContainer');
        if (!logs.length) {
            showEmpty(container, 'Записей в журнале AI нет');
            return;
        }
        container.innerHTML = '';
        logs.forEach(log => {
            const row = el('div', 'data-row data-row--log');
            row.appendChild(el('span', 'data-muted', log.timestamp));
            row.appendChild(el('span', 'data-title', log.source));
            const statusWrap = el('div', 'data-cell');
            statusWrap.appendChild(el('span', log.status === 'SUCCESS' ? 'tag tag-active' : 'tag tag-banned', log.status === 'SUCCESS' ? 'Успешно' : 'Ошибка'));
            row.appendChild(statusWrap);
            row.appendChild(el('span', 'data-muted', log.durationMs + ' мс'));
            const summary = el('div', log.status === 'ERROR' ? 'data-text log-error-text' : 'data-text', log.status === 'ERROR' ? log.details : log.promptPreview);
            row.appendChild(summary);
            const actions = el('div', 'data-actions');
            actions.appendChild(createBtn('Детали', '', () => openAiLogModal(log.id)));
            row.appendChild(actions);
            container.appendChild(row);
        });
    }
    document.getElementById('aiLogSearchInput').addEventListener('input', filterAndRenderAiLogs);
    document.getElementById('aiStatusFilter').addEventListener('change', filterAndRenderAiLogs);
    window.openAiLogModal = (id) => {
        const logs = allAiLogs || [];
        const log = logs.find(l => l.id === id);
        if (!log) return;
        document.getElementById('aiLogModalTitle').textContent = 'Запись #' + log.id + ' — ' + log.source;
        const body = document.getElementById('aiLogModalBody');
        body.innerHTML = '';
        const grid = el('div', 'profile-grid');
        grid.style.marginBottom = '16px';
        const fTime = el('div', 'profile-field');
        fTime.appendChild(el('span', 'field-label', 'Время'));
        fTime.appendChild(el('strong', 'field-val', log.timestamp));
        grid.appendChild(fTime);
        const fStat = el('div', 'profile-field');
        fStat.appendChild(el('span', 'field-label', 'Статус и задержка'));
        fStat.appendChild(el('strong', 'field-val', (log.status === 'SUCCESS' ? 'Успешно' : 'Ошибка') + ' (' + log.durationMs + ' мс)'));
        grid.appendChild(fStat);
        body.appendChild(grid);
        const gPrompt = el('div', 'form-group');
        gPrompt.appendChild(el('label', 'form-label', 'Фрагмент промпта'));
        gPrompt.appendChild(el('div', 'log-detail-box', log.promptPreview || '—'));
        body.appendChild(gPrompt);
        const gDetails = el('div', 'form-group');
        gDetails.appendChild(el('label', 'form-label', log.status === 'ERROR' ? 'Текст ошибки' : 'Ответ модели'));
        gDetails.appendChild(el('div', 'log-detail-box' + (log.status === 'ERROR' ? ' log-detail-box--error' : ''), log.details || '—'));
        body.appendChild(gDetails);
        document.getElementById('aiLogModal').style.display = 'flex';
    };
    window.closeAiLogModal = () => {
        document.getElementById('aiLogModal').style.display = 'none';
    };
    window.testAiConnection = async () => {
        const btn = document.getElementById('pingAiBtn');
        const oldText = btn.textContent;
        btn.disabled = true;
        btn.textContent = 'Проверка...';
        try {
            const res = await fetch('/api/admin/ai/ping', { method: 'POST' });
            if (res.ok) {
                await loadAiDiagnostics();
                await loadStats();
            }
        } finally {
            btn.disabled = false;
            btn.textContent = oldText;
        }
    };
    window.clearAiLogs = () => {
        askConfirm('Сброс статистики AI', 'Очистить счётчики запросов и журнал ошибок AI?', async () => {
            const res = await fetch('/api/admin/ai/logs', { method: 'DELETE' });
            if (res.ok) {
                await loadAiDiagnostics();
                await loadStats();
            }
        });
    };
    document.getElementById('cardSearchInput').addEventListener('input', (e) => {
        const q = e.target.value.toLowerCase();
        renderCards(allCards.filter(c => c.nameRu.toLowerCase().includes(q)));
    });
    window.openCardModal = (cardId) => {
        editingCard = allCards.find(c => c.id === cardId);
        if (!editingCard) return;
        document.getElementById('modalCardTitle').textContent = 'Карта: ' + editingCard.nameRu;
        document.getElementById('editCardName').value = editingCard.nameRu;
        const container = document.getElementById('editCardInterpretations');
        container.innerHTML = '';
        const fieldsMap = [
            { key: 'meaningOther', label: 'Общее значение' },
            { key: 'meaningLove', label: 'Любовь и отношения' },
            { key: 'meaningFinance', label: 'Финансы' },
            { key: 'meaningCareer', label: 'Карьера' },
            { key: 'meaningHealth', label: 'Здоровье' }
        ];
        editingCard.interpretations.forEach(interpretation => {
            const section = el('div', 'interp-section');
            section.dataset.interpretationId = interpretation.id;
            const title = interpretation.position === 'direct' ? 'Прямое положение' : 'Перевернутое положение';
            section.appendChild(el('h4', 'interp-title', title));
            fieldsMap.forEach(field => {
                const group = el('div', 'field-group');
                group.appendChild(el('label', 'field-label', field.label));
                const ta = el('textarea', 'admin-textarea');
                ta.dataset.field = field.key;
                ta.value = interpretation[field.key] || '';
                group.appendChild(ta);
                section.appendChild(group);
            });
            container.appendChild(section);
        });
        document.getElementById('cardEditModal').style.display = 'flex';
    };
    window.closeCardModal = () => {
        document.getElementById('cardEditModal').style.display = 'none';
        editingCard = null;
    };
    window.saveCardChanges = async () => {
        if (!editingCard) return;
        const updatedInterpretations = [];
        document.querySelectorAll('#editCardInterpretations .interp-section').forEach(block => {
            const obj = { id: Number(block.dataset.interpretationId) };
            block.querySelectorAll('textarea').forEach(ta => {
                obj[ta.dataset.field] = ta.value;
            });
            updatedInterpretations.push(obj);
        });
        const res = await fetch('/api/admin/cards/' + editingCard.id, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                nameRu: document.getElementById('editCardName').value,
                interpretations: updatedInterpretations
            })
        });
        if (res.ok) {
            closeCardModal();
            await loadCards();
            showAdminToast('Изменения карты сохранены');
        }
    };
    window.addEventListener('click', (e) => {
        if (e.target.id === 'userProfileModal') closeUserModal();
        if (e.target.id === 'reportDetailModal') closeReportDetailModal();
        if (e.target.id === 'commentsModal') closeCommentsModal();
        if (e.target.id === 'cardEditModal') closeCardModal();
        if (e.target.id === 'confirmModal') closeConfirmModal();
        if (e.target.id === 'aiLogModal') closeAiLogModal();
    });
    void Promise.all([
        loadStats(),
        loadUsers(),
        loadPosts(),
        loadReports(),
        loadCards()
    ]);
});