const tabLogin = document.getElementById('mode-login');
const tabRegister = document.getElementById('mode-register');
const usernameField = document.getElementById('field-username');
const usernameInput = document.getElementById('username');
const submitBtn = document.getElementById('submit-btn');
const messageBox = document.getElementById('message-box');
const authForm = document.getElementById('auth-form');

const passwordInput = document.getElementById('password');
const passwordToggle = document.getElementById('password-toggle');
const passwordError = document.getElementById('password-error');

const authLoader = document.getElementById('authLoader');
const authLoaderTitle = document.getElementById('authLoaderTitle');
const authLoaderSubtitle = document.getElementById('authLoaderSubtitle');

let isLoginMode = true;

function showAuthLoader(isRegister) {
    if (!authLoader) return;
    if (authLoaderTitle && authLoaderSubtitle) {
        if (isRegister) {
            authLoaderTitle.textContent = 'Создаём ваш профиль...';
            authLoaderSubtitle.textContent = 'Отправляем письмо вам на вашу почту. Пожалуйста, подождите.';
        } else {
            authLoaderTitle.textContent = 'Вход...';
            authLoaderSubtitle.textContent = 'Сайт загружается. Пожалуйста, подождите.';
        }
    }
    authLoader.classList.add('active');
}

function hideAuthLoader() {
    if (authLoader) {
        authLoader.classList.remove('active');
    }
}

function toggleAuthMode(toLogin) {
    isLoginMode = toLogin;

    if (tabLogin) tabLogin.classList.toggle('active', toLogin);
    if (tabRegister) tabRegister.classList.toggle('active', !toLogin);

    if (usernameField && usernameInput) {
        if (toLogin) {
            usernameField.classList.add('hide-field');
            usernameInput.removeAttribute('required');
        } else {
            usernameField.classList.remove('hide-field');
            usernameInput.setAttribute('required', 'true');
        }
    }

    if (submitBtn) {
        submitBtn.textContent = toLogin ? 'ВОЙТИ' : 'ЗАРЕГИСТРИРОВАТЬСЯ';
    }
    if (messageBox) {
        messageBox.textContent = '';
    }
}

if (tabLogin) {
    tabLogin.addEventListener('click', () => toggleAuthMode(true));
}
if (tabRegister) {
    tabRegister.addEventListener('click', () => toggleAuthMode(false));
}

document.addEventListener('DOMContentLoaded', () => {
    const urlParams = new URLSearchParams(window.location.search);
    if (messageBox) {
        if (urlParams.get('verified') === 'true') {
            messageBox.style.color = '#a370ff';
            messageBox.textContent = 'Электронный адрес успешно активирован. Теперь вы можете войти.';
        } else if (urlParams.get('error') === 'invalid_token') {
            messageBox.style.color = '#ff5252';
            messageBox.textContent = 'Связующий токен судьбы не найден или его время истекло.';
        }
    }
});

if (passwordToggle && passwordInput) {
    passwordToggle.addEventListener('click', function (e) {
        e.preventDefault();
        const isPassword = passwordInput.getAttribute('type') === 'password';
        passwordInput.setAttribute('type', isPassword ? 'text' : 'password');
        passwordToggle.classList.toggle('hidden-mode', !isPassword);
    });
}

if (passwordInput && passwordError) {
    passwordInput.addEventListener('input', function () {
        if (passwordInput.value.length > 0 && passwordInput.value.length < 8) {
            passwordError.classList.add('show-error');
        } else {
            passwordError.classList.remove('show-error');
        }
    });
}

if (authForm) {
    authForm.addEventListener('submit', function(e) {
        e.preventDefault();
        if (messageBox) messageBox.textContent = '';

        const password = passwordInput ? passwordInput.value : '';

        if (password.length < 8) {
            if (passwordError) passwordError.classList.add('show-error');
            if (messageBox) {
                messageBox.style.color = '#ff5252';
                messageBox.textContent = 'Исправьте ошибки в форме перед отправкой';
            }
            return;
        }

        const emailInput = document.getElementById('email');
        const email = emailInput ? emailInput.value.trim().toLowerCase() : '';
        const isRegisterTabActive = tabRegister ? tabRegister.classList.contains('active') : false;
        const url = isRegisterTabActive ? '/api/auth/register' : '/api/auth/login';

        const bodyData = { email, password };
        if (isRegisterTabActive && usernameInput) {
            bodyData.username = usernameInput.value.trim();
        }

        const originalBtnText = submitBtn ? submitBtn.textContent : 'ВОЙТИ';
        if (submitBtn) {
            submitBtn.disabled = true;
            submitBtn.textContent = 'Вход...';
        }

        showAuthLoader(isRegisterTabActive);

        fetch(url, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(bodyData)
        })
            .then(async res => {
                const text = await res.text();
                let data = {};
                try {
                    data = text ? JSON.parse(text) : {};
                } catch (e) {
                    throw new Error('Сервер вернул некорректный ответ: ' + res.status);
                }

                if (!res.ok) {
                    const serverError = data.ошибка
                        || (data.errors && data.errors[0] && data.errors[0].defaultMessage)
                        || data.message
                        || ('Ошибка сервера: ' + res.status);
                    throw new Error(serverError);
                }
                return data;
            })

            .then(data => {
                if (!isRegisterTabActive) {
                    localStorage.setItem('fate-user-email', email);
                    window.location.replace(data.redirectUrl || ('/main?user=' + encodeURIComponent(email)));
                } else {
                    hideAuthLoader();
                    const authFrame = document.querySelector('.auth-frame');
                    if (authFrame) {
                        authFrame.style.opacity = '0';
                        setTimeout(() => {
                            const authFrame = document.querySelector('.auth-frame');
                            if (authFrame) {
                                authFrame.style.opacity = '0';
                                setTimeout(() => {
                                    authFrame.innerHTML = `
                                <div class="auth-notification-zone">
                                    <h2>Послание отправлено</h2>
                                    <p>${data.сообщение || 'На вашу почту отправлено письмо для подтверждения аккаунта.'}</p>
                                    <p style="font-size: 14px; color: var(--text-3);">
                                        Пожалуйста, проверьте ваш почтовый ящик (включая папку «Спам») и перейдите по ссылке внутри письма, чтобы активировать ваш аккаунт.
                                    </p>
                                    <button type="button" class="btn-action" onclick="window.location.reload()">Вернуться ко входу</button>
                                </div>
                            `;
                                    authFrame.style.opacity = '1';
                                }, 350);
                            }

                        });
                    }
                }
            })
            .catch(error => {
                hideAuthLoader();
                if (messageBox) {
                    messageBox.style.color = '#ff5252';
                    messageBox.textContent = error.message || 'Ошибка соединения с сервером';
                }
                if (submitBtn) {
                    submitBtn.disabled = false;
                    submitBtn.textContent = originalBtnText;
                }
            });
    });
}

const fog = document.getElementById('mystic-fog');
if (fog) {
    window.addEventListener('mousemove', (e) => {
        const centerX = window.innerWidth / 2;
        const centerY = window.innerHeight / 2;
        const mouseX = (e.clientX - centerX) / window.innerWidth;
        const mouseY = (e.clientY - centerY) / window.innerHeight;
        const moveX = mouseX * -40;
        const moveY = mouseY * -40;
        fog.style.transform = `translate(${moveX}px, ${moveY}px) scale(1.05)`;
    });
}
