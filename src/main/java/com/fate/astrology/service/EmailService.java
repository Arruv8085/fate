package com.fate.astrology.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    public EmailService(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    public void sendVerificationEmail(String toEmail, String username, String token) {

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            Context context = new Context();
            context.setVariable("username", username);

            // Ссылка для подтверждения на вашем рабочем свободном порту 8081
            String verifyUrl = "http://localhost:8080/api/auth/verify?token=" + token;
            context.setVariable("verifyUrl", verifyUrl);

            // Рендерим HTML-шаблон из src/main/resources/templates/verification-email.html
            String htmlContent = templateEngine.process("verification-email", context);

            // ИСПРАВЛЕНИЕ: Пишем красивый, синтаксически верный адрес.
            // Теперь SMTP-сервер примет его без ошибок, и Java не будет падать при старте!
            String formattedFrom = "Fate | Книга Судеб <noreply@yourfate.ru>";
            helper.setFrom(formattedFrom);

            helper.setTo(toEmail); // Сюда прилетит адрес реального пользователя из формы (Gmail)

            // Передаем кодировку UTF-8 для темы письма, чтобы русский текст не ломался
            message.setSubject("Подтверждение вашей Судьбы на проекте Fate", StandardCharsets.UTF_8.name());

            helper.setText(htmlContent, true); // true указывает на отправку красивого HTML

            // Отправляем письмо
            mailSender.send(message);

        } catch (MessagingException e) {
            throw new RuntimeException("Ошибка отправки мистического письма на " + toEmail, e);
        }
    }
}
