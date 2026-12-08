package com.fate.astrology.controller;

import com.fate.astrology.dto.LoginRequest;
import com.fate.astrology.dto.RegistrationRequest;
import com.fate.astrology.entity.Role;
import com.fate.astrology.entity.User;
import com.fate.astrology.service.UserService;
import com.fate.astrology.service.EmailService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final EmailService emailService;

    public AuthController(UserService userService, EmailService emailService) {
        this.userService = userService;
        this.emailService = emailService;
    }

    // 1. РЕГИСТРАЦИЯ ПОЛЬЗОВАТЕЛЯ С ОТПРАВКОЙ ПИСЬМА
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegistrationRequest registrationRequest) {
        try {
            // Генерируем уникальный токен верификации
            String token = UUID.randomUUID().toString();

            // Передаем запрос и токен в сервис для создания неподтвержденного пользователя
            userService.registerNewUser(registrationRequest, token);

            // Отправляем реальное письмо подтверждения на почту
            emailService.sendVerificationEmail(
                    registrationRequest.getEmail(),
                    registrationRequest.getUsername(),
                    token
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "сообщение", "На вашу почту отправлено письмо. Пожалуйста, подтвердите ваш электронный адрес для активации аккаунта."
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("ошибка", e.getMessage()));
        }
    }

    // 2. ПОДТВЕРЖДЕНИЕ АККАУНТА ПРИ КЛИКЕ ИЗ ПИСЬМА
    @GetMapping("/verify")
    public ResponseEntity<Void> verifyAccount(@RequestParam("token") String token) {
        try {
            // Активируем аккаунт в базе данных через сервис
            userService.verifyUserToken(token);

            // Перенаправляем пользователя на фронтенд-страницу авторизации с флагом успеха
            HttpHeaders headers = new HttpHeaders();
            headers.setLocation(URI.create("/login?verified=true"));
            return new ResponseEntity<>(headers, HttpStatus.SEE_OTHER);

        } catch (IllegalArgumentException e) {
            // Если токен невалиден или просрочен, перенаправляем с ошибкой
            HttpHeaders headers = new HttpHeaders();
            headers.setLocation(URI.create("/login?error=invalid_token"));
            return new ResponseEntity<>(headers, HttpStatus.SEE_OTHER);
        }
    }

    // 3. ВХОД НА САЙТ С СТРОГОЙ ПРОВЕРКОЙ ВЕРИФИКАЦИИ И БЕЗОПАСНОСТИ
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest loginRequest, HttpServletRequest request) {
        try {
            // Вызов оригинальной аутентификации через UserService (с проверкой BCrypt)
            User user = userService.authenticateUser(loginRequest);

            // Жесткая проверка: если почта не подтверждена, выкидываем ошибку авторизации
            if (!user.isVerified()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                        "ошибка", "Для входа на сайт необходимо подтвердить ваш электронный адрес. Пожалуйста, проверьте почтовый ящик."
                ));
            }
            if (user.isBanned()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                        "ошибка", "Ваш аккаунт заблокирован."
                ));
            }

            // Если подтвержден — создаем сессию и сохраняем почту с ролью
            HttpSession session = request.getSession(true);
            session.setAttribute("userEmail", user.getEmail());
            session.setAttribute("userRole", user.getRole().name());

            // Определяем маршрут: администратора ведем в /admin, обычного пользователя — на /main
            String encodedEmail = URLEncoder.encode(user.getEmail(), StandardCharsets.UTF_8);
            String redirectUrl = (user.getRole() == Role.ADMIN)
                    ? "/admin"
                    : "/main?user=" + encodedEmail;

            return ResponseEntity.ok(Map.of(
                    "сообщение", "Вход успешно выполнен",
                    "почта", user.getEmail(),
                    "роль", user.getRole().name(),
                    "redirectUrl", redirectUrl
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("ошибка", e.getMessage()));
        }
    }
}
