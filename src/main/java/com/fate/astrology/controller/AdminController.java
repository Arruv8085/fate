package com.fate.astrology.controller;

import com.fate.astrology.entity.*;
import com.fate.astrology.repository.*;
import com.fate.astrology.service.AiService;
import com.fate.astrology.service.DivinationService;
import com.fate.astrology.service.PostService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final PostCommentRepository postCommentRepository;
    private final DivinationHistoryRepository divinationHistoryRepository;
    private final CardRepository cardRepository;
    private final AiService aiService;
    private final DivinationService divinationService;
    private final PostService postService;
    private final JdbcTemplate jdbcTemplate;

    public AdminController(UserRepository userRepository,
                           PostRepository postRepository,
                           PostCommentRepository postCommentRepository,
                           DivinationHistoryRepository divinationHistoryRepository,
                           CardRepository cardRepository,
                           AiService aiService,
                           DivinationService divinationService,
                           PostService postService,
                           JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.postCommentRepository = postCommentRepository;
        this.divinationHistoryRepository = divinationHistoryRepository;
        this.cardRepository = cardRepository;
        this.aiService = aiService;
        this.divinationService = divinationService;
        this.postService = postService;
        this.jdbcTemplate = jdbcTemplate;
    }

    private User getAuthenticatedAdmin(HttpSession session) {
        String email = (String) session.getAttribute("userEmail");
        if (email == null) return null;
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || user.getRole() != Role.ADMIN) return null;
        return user;
    }

    @GetMapping("/admin")
    public String showAdminPage(Model model, HttpSession session) {
        User admin = getAuthenticatedAdmin(session);
        if (admin == null) return "redirect:/main";

        model.addAttribute("currentUser", admin);
        model.addAttribute("username", admin.getUsername());
        return "admin";
    }

    // ==========================================================================
    // 1. ОБЩАЯ СТАТИСТИКА И НАСТРОЙКИ ЛЕНТЫ
    // ==========================================================================
    @GetMapping("/api/admin/overview")
    @ResponseBody
    public ResponseEntity<?> getOverviewStats(HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        Long openReports = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM post_reports WHERE status = 'OPEN'", Long.class);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalPosts", postRepository.count());
        stats.put("totalDivinations", divinationHistoryRepository.count());
        stats.put("aiAccuracyRate", aiService.getSuccessRate());
        stats.put("openReportsCount", openReports != null ? openReports : 0L);
        stats.put("maxPostLength", postService.getMaxPostLength());

        return ResponseEntity.ok(stats);
    }

    @PutMapping("/api/admin/settings/feed")
    @ResponseBody
    public ResponseEntity<?> updateFeedSettings(@RequestBody Map<String, Object> payload, HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        if (payload.containsKey("maxPostLength")) {
            int maxLen = Integer.parseInt(payload.get("maxPostLength").toString());
            postService.setMaxPostLength(maxLen);
        }
        return ResponseEntity.ok(Map.of("success", true));
    }

    // ==========================================================================
    // 2. ПОЛЬЗОВАТЕЛИ
    // ==========================================================================
    @GetMapping("/api/admin/users")
    @ResponseBody
    public ResponseEntity<?> getAllUsers(HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        List<Map<String, Object>> usersList = userRepository.findAll().stream().map(u -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", u.getId());
            map.put("username", u.getUsername());
            map.put("email", u.getEmail());
            map.put("role", u.getRole().name());
            map.put("verified", u.isVerified());
            map.put("banned", u.isBanned());
            map.put("createdAt", u.getCreatedAt() != null ? u.getCreatedAt().toLocalDate().toString() : "—");
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(usersList);
    }

    @GetMapping("/api/admin/users/{id}/details")
    @ResponseBody
    @Transactional(readOnly = true)
    public ResponseEntity<?> getUserDetails(@PathVariable Long id, HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        User target = userRepository.findById(id).orElse(null);
        if (target == null) return ResponseEntity.notFound().build();

        long postsCount = postRepository.findAll().stream()
                .filter(p -> p.getUser() != null && p.getUser().getId().equals(id))
                .count();

        long commentsCount = postCommentRepository.findAll().stream()
                .filter(c -> c.getUser() != null && c.getUser().getId().equals(id))
                .count();

        List<?> userHistory = divinationService.getUserHistory(target.getEmail());
        long divinationsCount = userHistory != null ? userHistory.size() : 0;

        Long followersCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_follows WHERE following_id = ?", Long.class, id);
        Long followingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_follows WHERE follower_id = ?", Long.class, id);
        Long reportsReceived = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM post_reports WHERE target_author_id = ?", Long.class, id);
        Long hiddenByCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_hidden_authors WHERE hidden_user_id = ?", Long.class, id);

        Map<String, Object> details = new HashMap<>();
        details.put("id", target.getId());
        details.put("username", target.getUsername());
        details.put("email", target.getEmail());
        details.put("role", target.getRole().name());
        details.put("verified", target.isVerified());
        details.put("banned", target.isBanned());
        details.put("avatarPath", target.getAvatarPath());
        details.put("createdAt", target.getCreatedAt() != null ? target.getCreatedAt().format(DATE_FMT) : "—");
        details.put("postsCount", postsCount);
        details.put("commentsCount", commentsCount);
        details.put("divinationsCount", divinationsCount);
        details.put("followersCount", followersCount != null ? followersCount : 0L);
        details.put("followingCount", followingCount != null ? followingCount : 0L);
        details.put("reportsReceivedCount", reportsReceived != null ? reportsReceived : 0L);
        details.put("hiddenByCount", hiddenByCount != null ? hiddenByCount : 0L);

        return ResponseEntity.ok(details);
    }

    @PostMapping("/api/admin/users/{id}/ban")
    @ResponseBody
    public ResponseEntity<?> toggleUserBan(@PathVariable Long id, HttpSession session) {
        User admin = getAuthenticatedAdmin(session);
        if (admin == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        if (admin.getId().equals(id)) return ResponseEntity.badRequest().body(Map.of("error", "Нельзя заблокировать самого себя"));

        User target = userRepository.findById(id).orElse(null);
        if (target == null) return ResponseEntity.notFound().build();

        target.setBanned(!target.isBanned());
        userRepository.save(target);
        return ResponseEntity.ok(Map.of("message", target.isBanned() ? "Пользователь заблокирован" : "Пользователь разблокирован"));
    }

    @DeleteMapping("/api/admin/users/{id}")
    @ResponseBody
    public ResponseEntity<?> deleteUser(@PathVariable Long id, HttpSession session) {
        User admin = getAuthenticatedAdmin(session);
        if (admin == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        if (admin.getId().equals(id)) return ResponseEntity.badRequest().body(Map.of("error", "Нельзя удалить свой аккаунт"));
        userRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Пользователь удален"));
    }
    // ==========================================================================
// 3. ПОСТЫ И КОММЕНТАРИИ
// ==========================================================================
    @GetMapping("/api/admin/posts")
    @ResponseBody
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAllPostsForAdmin(HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        List<Map<String, Object>> postsList = postRepository.findAll().stream().map(p -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", p.getId());
            map.put("author", p.getUser() != null ? p.getUser().getUsername() : "Неизвестно");
            map.put("content", p.getContent());
            map.put("imagePath", p.getImagePath());
            map.put("commentsCount", p.getComments() != null ? p.getComments().size() : 0);
            map.put("createdAt", p.getCreatedAt() != null ? p.getCreatedAt().format(DATE_FMT) : "—");
            return map;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(postsList);
    }
    @GetMapping("/api/admin/posts/{postId}/comments")
    @ResponseBody
    @Transactional(readOnly = true)
    public ResponseEntity<?> getPostComments(@PathVariable Long postId, HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        Post post = postRepository.findById(postId).orElse(null);
        if (post == null) return ResponseEntity.notFound().build();
        List<Map<String, Object>> comments = post.getComments().stream().map(c -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", c.getId());
            map.put("author", c.getUser() != null ? c.getUser().getUsername() : "Неизвестно");
            map.put("content", c.getContent());
            map.put("createdAt", c.getCreatedAt() != null ? c.getCreatedAt().format(DATE_FMT) : "—");
            return map;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(comments);
    }
    @DeleteMapping("/api/admin/posts/{id}")
    @ResponseBody
    public ResponseEntity<?> deletePostByAdmin(@PathVariable Long id, HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        postRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Публикация удалена"));
    }
    @DeleteMapping("/api/admin/comments/{commentId}")
    @ResponseBody
    @Transactional
    public ResponseEntity<?> deleteCommentByAdmin(@PathVariable Long commentId, HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        PostComment comment = postCommentRepository.findById(commentId).orElse(null);
        if (comment != null) {
            if (comment.getPost() != null) {
                comment.getPost().getComments().remove(comment);
            }
            postCommentRepository.delete(comment);
        }
        return ResponseEntity.ok(Map.of("message", "Комментарий удален"));
    }
    // ==========================================================================
// 4. ЖАЛОБЫ ИЗ ЛЕНТЫ
// ==========================================================================
    @GetMapping("/api/admin/reports")
    @ResponseBody
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAllReports(HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        try {
            String sql = "SELECT id, post_id, target_author_id, reporter_id, reason, details, status, created_at " +
                    "FROM post_reports " +
                    "ORDER BY CASE WHEN status = 'OPEN' THEN 0 ELSE 1 END, id DESC";
            List<Map<String, Object>> reports = jdbcTemplate.query(sql, (rs, rowNum) -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getLong("id"));
                Long postId = rs.getObject("post_id") != null ? rs.getLong("post_id") : null;
                Long targetAuthorId = rs.getObject("target_author_id") != null ? rs.getLong("target_author_id") : null;
                Long reporterId = rs.getObject("reporter_id") != null ? rs.getLong("reporter_id") : null;
                m.put("postId", postId);
                m.put("targetAuthorId", targetAuthorId);
                m.put("reason", rs.getString("reason"));
                m.put("details", rs.getString("details"));
                m.put("status", rs.getString("status"));
                String targetName = targetAuthorId != null
                        ? userRepository.findById(targetAuthorId).map(User::getUsername).orElse("Пользователь #" + targetAuthorId)
                        : "Неизвестно";
                String reporterName = reporterId != null
                        ? userRepository.findById(reporterId).map(User::getUsername).orElse("Пользователь #" + reporterId)
                        : "Аноним";
                m.put("targetAuthorName", targetName);
                m.put("reporterName", reporterName);
                if (postId != null) {
                    Post p = postRepository.findById(postId).orElse(null);
                    m.put("postPreview", p != null ? p.getContent() : "Публикация удалена");
                    m.put("postImagePath", p != null ? p.getImagePath() : null);
                } else {
                    m.put("postPreview", "Без привязки к посту");
                    m.put("postImagePath", null);
                }
                Timestamp ts = rs.getTimestamp("created_at");
                m.put("createdAt", ts != null ? ts.toLocalDateTime().format(DATE_FMT) : "—");
                return m;
            });
            return ResponseEntity.ok(reports);
        } catch (Exception e) {
            log.error("Ошибка загрузки списка жалоб", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Не удалось загрузить жалобы"));
        }
    }
    @PostMapping("/api/admin/reports/{id}/resolve-delete-post")
    @ResponseBody
    @Transactional
    public ResponseEntity<?> resolveReportDeletePost(@PathVariable Long id, HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        Long postId = jdbcTemplate.queryForObject("SELECT post_id FROM post_reports WHERE id = ?", Long.class, id);
        if (postId != null && postRepository.existsById(postId)) {
            postRepository.deleteById(postId);
        }
        jdbcTemplate.update("UPDATE post_reports SET status = 'RESOLVED' WHERE id = ?", id);
        return ResponseEntity.ok(Map.of("success", true));
    }
    @PostMapping("/api/admin/reports/{id}/resolve-ban-user")
    @ResponseBody
    @Transactional
    public ResponseEntity<?> resolveReportBanUser(@PathVariable Long id, HttpSession session) {
        User admin = getAuthenticatedAdmin(session);
        if (admin == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        Long targetUserId = jdbcTemplate.queryForObject("SELECT target_author_id FROM post_reports WHERE id = ?", Long.class, id);
        if (targetUserId != null && !targetUserId.equals(admin.getId())) {
            userRepository.findById(targetUserId).ifPresent(u -> {
                u.setBanned(true);
                userRepository.save(u);
            });
        }
        jdbcTemplate.update("UPDATE post_reports SET status = 'RESOLVED' WHERE id = ?", id);
        return ResponseEntity.ok(Map.of("success", true));
    }
    @PostMapping("/api/admin/reports/{id}/dismiss")
    @ResponseBody
    public ResponseEntity<?> dismissReport(@PathVariable Long id, HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        jdbcTemplate.update("UPDATE post_reports SET status = 'DISMISSED' WHERE id = ?", id);
        return ResponseEntity.ok(Map.of("success", true));
    }
    @GetMapping("/api/admin/cards")
    @ResponseBody
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAllCards(HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        var cards = cardRepository.findAllWithInterpretations();
        var result = new ArrayList<Map<String, Object>>();

        for (Card c : cards) {
            var cardMap = new HashMap<String, Object>();
            cardMap.put("id", c.getId());
            cardMap.put("nameRu", c.getNameRu());
            cardMap.put("arcanaType", c.getArcanaType());
            cardMap.put("imagePath", c.getImagePath());
            cardMap.put("interpretations", mapCardInterpretations(c.getInterpretations()));
            result.add(cardMap);
        }

        return ResponseEntity.ok(result);
    }

    private Object mapCardInterpretations(Iterable<Interpretation> interpretationsList) {
        var mappedList = new ArrayList<Map<String, Object>>();
        for (Interpretation item : interpretationsList) {
            var map = new HashMap<String, Object>();
            map.put("id", item.getId());
            map.put("position", item.getPosition());
            map.put("meaningLove", item.getMeaningLove());
            map.put("meaningFinance", item.getMeaningFinance());
            map.put("meaningCareer", item.getMeaningCareer());
            map.put("meaningHealth", item.getMeaningHealth());
            map.put("meaningOther", item.getMeaningOther());
            mappedList.add(map);
        }
        return mappedList;
    }

    @PutMapping("/api/admin/cards/{id}")
    @ResponseBody
    @Transactional
    public ResponseEntity<?> updateCard(@PathVariable Long id,
                                        @RequestBody Map<String, Object> payload,
                                        HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        Card card = cardRepository.findById(id).orElse(null);
        if (card == null) return ResponseEntity.notFound().build();
        if (payload.containsKey("nameRu")) {
            String newName = (String) payload.get("nameRu");
            if (newName != null && !newName.trim().isEmpty()) {
                card.setNameRu(newName.trim());
            }
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> interpretationsPayload = (List<Map<String, Object>>) payload.get("interpretations");
        if (interpretationsPayload != null) {
            for (Map<String, Object> item : interpretationsPayload) {
                Long interpretationId = Long.valueOf(item.get("id").toString());
                card.getInterpretations().stream()
                        .filter(i -> i.getId().equals(interpretationId))
                        .findFirst()
                        .ifPresent(interpretation -> {
                            interpretation.setMeaningLove((String) item.get("meaningLove"));
                            interpretation.setMeaningFinance((String) item.get("meaningFinance"));
                            interpretation.setMeaningCareer((String) item.get("meaningCareer"));
                            interpretation.setMeaningHealth((String) item.get("meaningHealth"));
                            interpretation.setMeaningOther((String) item.get("meaningOther"));
                        });
            }
        }
        cardRepository.save(card);
        return ResponseEntity.ok(Map.of("message", "Карта и толкования сохранены"));
    }
    // ==========================================================================
// 6. СТАТИСТИКА И ДИАГНОСТИКА AI
// ==========================================================================
    @GetMapping("/api/admin/ai/stats")
    @ResponseBody
    public ResponseEntity<?> getAiDiagnostics(HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(aiService.getAiDiagnostics());
    }
    @PostMapping("/api/admin/ai/ping")
    @ResponseBody
    public ResponseEntity<?> pingAiService(HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok(aiService.pingAi());
    }
    @DeleteMapping("/api/admin/ai/logs")
    @ResponseBody
    public ResponseEntity<?> clearAiLogs(HttpSession session) {
        if (getAuthenticatedAdmin(session) == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        aiService.resetStatsAndLogs();
        return ResponseEntity.ok(Map.of("message", "Статистика и журнал AI очищены"));
    }
}
