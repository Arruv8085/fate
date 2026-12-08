package com.fate.astrology.controller;

import com.fate.astrology.dto.CommentDto;
import com.fate.astrology.dto.PostDto;
import com.fate.astrology.entity.User;
import com.fate.astrology.repository.UserRepository;
import com.fate.astrology.service.AiService;
import com.fate.astrology.service.PostService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/divination")
@CrossOrigin(origins = "*")
public class DivinationRestController {

    private final AiService aiService;
    private final PostService postService;
    private final UserRepository userRepository;

    public DivinationRestController(AiService aiService, PostService postService, UserRepository userRepository) {
        this.aiService = aiService;
        this.postService = postService;
        this.userRepository = userRepository;
    }

    @PostMapping("/reports/create")
    public ResponseEntity<?> createReport(@RequestBody Map<String, Object> payload, HttpSession session) {
        String userEmail = (String) session.getAttribute("userEmail");
        User currentUser = userEmail != null ? userRepository.findByEmail(userEmail).orElse(null) : null;

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Вы должны быть авторизованы"));
        }

        Long postId = payload.get("postId") != null && !payload.get("postId").toString().isBlank()
                ? Long.valueOf(payload.get("postId").toString()) : null;
        Long authorId = payload.get("authorId") != null && !payload.get("authorId").toString().isBlank()
                ? Long.valueOf(payload.get("authorId").toString()) : null;
        String reason = payload.get("reason") != null ? payload.get("reason").toString() : "OTHER";
        String details = payload.get("details") != null ? payload.get("details").toString() : "";

        postService.createReport(postId, authorId, currentUser.getId(), reason, details);
        return ResponseEntity.ok(Map.of("success", true));
    }
    @PostMapping("/ask")
    public ResponseEntity<Map<String, String>> processDivination(@RequestBody Map<String, String> request) {
        String userQuestion = request.get("question");

        if (userQuestion == null || userQuestion.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("response", "Сформулируйте Ваш вопрос, чтобы карты могли дать ответ."));
        }

        String divinationSystemPrompt = "Вы — мудрый таролог. " +
                "ОБЯЗАТЕЛЬНО ОТВЕЧАЙТЕ НА РУССКОМ ЯЗЫКЕ. СТРОГИЙ ЗАПРЕТ на английские слова, technical tags и символы. " +
                "Дайте глубокий, мистический, но лаконичный ответ на вопрос пользователя (максимум 3-4 предложения). " +
                "Соблюдайте гендерный нейтралитет. Не используйте термины 'психология', 'психолог'.";

        String divinationUserPrompt = "Пользователь задает вопрос картам: \"" + userQuestion + "\". Дай предсказание.";

        String aiAnswer = aiService.askAi(divinationSystemPrompt, divinationUserPrompt, 500);

        if (aiAnswer == null || aiAnswer.trim().isEmpty()) {
            aiAnswer = "Что-то пошло не так. Закройте глаза, сделайте глубокий вдох и повторите свой вопрос через полминуты.";
        }

        return ResponseEntity.ok(Map.of("response", aiAnswer.trim()));
    }
 @PostMapping("/likes/toggle/{id}")
    public ResponseEntity<?> toggleLike(@PathVariable Long id, HttpSession session) {
        String userEmail = (String) session.getAttribute("userEmail");
        User currentUser = userEmail != null ? userRepository.findByEmail(userEmail).orElse(null) : null;

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Вы должны быть авторизованы"));
        }

        boolean liked = postService.toggleLike(id, currentUser.getId());

        long newCount = postService.getAllPosts(currentUser.getId()).stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .map(PostDto::getLikesCount)
                .orElse(0L);

        return ResponseEntity.ok(Map.of("liked", liked, "likesCount", newCount));
    }

    // ИСПРАВЛЕНО: Полностью уникальный изолированный путь
    @PostMapping("/comments/add/{id}")
    public ResponseEntity<?> addComment(@PathVariable Long id, @RequestBody Map<String, String> payload, HttpSession session) {
        String userEmail = (String) session.getAttribute("userEmail");
        User currentUser = userEmail != null ? userRepository.findByEmail(userEmail).orElse(null) : null;

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Вы должны быть авторизованы"));
        }

        String content = payload.get("content");
        if (content == null || content.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Комментарий не может быть пустым"));
        }

        CommentDto comment = postService.addComment(id, currentUser.getId(), content);
        return ResponseEntity.ok(comment);
    }

    // ИСПРАВЛЕНО: Убрали слово /posts/, чтобы Spring Security перестал блокировать запрос
    @PostMapping("/shares/add/{id}")
    public ResponseEntity<?> incrementShare(@PathVariable Long id, HttpSession session) {
        String userEmail = (String) session.getAttribute("userEmail");
        User currentUser = userEmail != null ? userRepository.findByEmail(userEmail).orElse(null) : null;

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Вы должны быть авторизованы"));
        }

        long newSharesCount = postService.incrementShare(id, currentUser.getId());
        return ResponseEntity.ok(Map.of("sharesCount", newSharesCount));
    }
    @PostMapping("/users/hide/{id}")
    public ResponseEntity<?> hideAuthor(@PathVariable Long id, HttpSession session) {
        String userEmail = (String) session.getAttribute("userEmail");
        User currentUser = userEmail != null ? userRepository.findByEmail(userEmail).orElse(null) : null;

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Вы должны быть авторизованы"));
        }

        postService.hideAuthor(currentUser.getId(), id);
        return ResponseEntity.ok(Map.of("hidden", true));
    }

    @PostMapping("/profile/update-avatar")
    public ResponseEntity<?> updateAvatar(@RequestBody Map<String, String> payload, HttpSession session) {
        String userEmail = (String) session.getAttribute("userEmail");
        User currentUser = userEmail != null ? userRepository.findByEmail(userEmail).orElse(null) : null;

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Вы должны быть авторизованы"));
        }

        String avatarName = payload.get("avatarName");
        if (avatarName == null || avatarName.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Неверное имя файла аватара"));
        }

        String cleanName = avatarName.trim();
        if (cleanName.startsWith("/images/")) {
            cleanName = cleanName.substring("/images/".length());
        }

        if (cleanName.contains("..") || !(cleanName.endsWith(".jpg") || cleanName.endsWith(".jpeg") || cleanName.endsWith(".png") || cleanName.endsWith(".webp"))) {
            return ResponseEntity.badRequest().body(Map.of("error", "Недопустимый формат аватара"));
        }

        currentUser.setAvatarPath(cleanName);
        userRepository.save(currentUser);

        return ResponseEntity.ok(Map.of("success", true, "avatarPath", cleanName));
    }

    @PostMapping("/users/follow/{id}")
    public ResponseEntity<?> toggleFollow(@PathVariable Long id, HttpSession session) {
        String userEmail = (String) session.getAttribute("userEmail");
        User currentUser = userEmail != null ? userRepository.findByEmail(userEmail).orElse(null) : null;

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Вы должны быть авторизованы"));
        }

        boolean followed = postService.toggleFollow(currentUser.getId(), id);
        return ResponseEntity.ok(Map.of("followed", followed));
    }
}
