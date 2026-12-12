package com.fate.astrology.service;

import com.fate.astrology.dto.CommentDto;
import com.fate.astrology.dto.PostDto;
import com.fate.astrology.entity.Post;
import com.fate.astrology.entity.PostComment;
import com.fate.astrology.entity.PostLike;
import com.fate.astrology.entity.User;
import com.fate.astrology.repository.PostCommentRepository;
import com.fate.astrology.repository.PostLikeRepository;
import com.fate.astrology.repository.PostRepository;
import com.fate.astrology.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PostService {

    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final PostCommentRepository postCommentRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;

    public PostService(PostRepository postRepository, PostLikeRepository postLikeRepository,
                       PostCommentRepository postCommentRepository, UserRepository userRepository,
                       JdbcTemplate jdbcTemplate) {
        this.postRepository = postRepository;
        this.postLikeRepository = postLikeRepository;
        this.postCommentRepository = postCommentRepository;
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void initFeedTables() {
        try {
            jdbcTemplate.execute("ALTER TABLE posts ADD COLUMN IF NOT EXISTS image_path VARCHAR(255)");
            jdbcTemplate.execute("ALTER TABLE posts ADD COLUMN IF NOT EXISTS shares_count BIGINT DEFAULT 0");
        } catch (Exception ignored) {}

        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS user_follows (" +
                        "follower_id BIGINT NOT NULL, " +
                        "following_id BIGINT NOT NULL, " +
                        "PRIMARY KEY (follower_id, following_id))"
        );

        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS user_hidden_authors (" +
                        "user_id BIGINT NOT NULL, " +
                        "hidden_user_id BIGINT NOT NULL, " +
                        "PRIMARY KEY (user_id, hidden_user_id))"
        );

        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS user_reposts (" +
                        "user_id BIGINT NOT NULL, " +
                        "post_id BIGINT NOT NULL, " +
                        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                        "PRIMARY KEY (user_id, post_id))"
        );

        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS post_reports (" +
                        "id BIGSERIAL PRIMARY KEY, " +
                        "post_id BIGINT, " +
                        "target_author_id BIGINT, " +
                        "reporter_id BIGINT, " +
                        "reason VARCHAR(64), " +
                        "details TEXT, " +
                        "status VARCHAR(32) DEFAULT 'OPEN', " +
                        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
        );

        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS app_settings (" +
                        "setting_key VARCHAR(64) PRIMARY KEY, " +
                        "setting_value VARCHAR(255))"
        );

        Integer settingsCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM app_settings WHERE setting_key = 'max_post_length'",
                Integer.class
        );
        if (settingsCount == null || settingsCount == 0) {
            jdbcTemplate.update(
                    "INSERT INTO app_settings (setting_key, setting_value) VALUES ('max_post_length', '1200')"
            );
        }
    }

    public int getMaxPostLength() {
        try {
            String val = jdbcTemplate.queryForObject(
                    "SELECT setting_value FROM app_settings WHERE setting_key = 'max_post_length'",
                    String.class
            );
            return val != null ? Integer.parseInt(val) : 1200;
        } catch (Exception e) {
            return 1200;
        }
    }

    public void setMaxPostLength(int maxLength) {
        int safeLen = Math.max(100, Math.min(10000, maxLength));
        int updated = jdbcTemplate.update(
                "UPDATE app_settings SET setting_value = ? WHERE setting_key = 'max_post_length'",
                String.valueOf(safeLen)
        );
        if (updated == 0) {
            jdbcTemplate.update(
                    "INSERT INTO app_settings (setting_key, setting_value) VALUES ('max_post_length', ?)",
                    String.valueOf(safeLen)
            );
        }
    }

    public Post createPost(Long userId, String content) {
        return createPost(userId, content, null);
    }

    public Post createPost(Long userId, String content, String imagePath) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        int maxLen = getMaxPostLength();
        String trimmed = content.length() > maxLen ? content.substring(0, maxLen) : content;

        Post post = new Post(user, trimmed);
        post.setImagePath(imagePath);
        return postRepository.save(post);
    }

    public void createReport(Long postId, Long targetAuthorId, Long reporterId, String reason, String details) {
        jdbcTemplate.update(
                "INSERT INTO post_reports (post_id, target_author_id, reporter_id, reason, details, status, created_at) " +
                        "VALUES (?, ?, ?, ?, ?, 'OPEN', CURRENT_TIMESTAMP)",
                postId,
                targetAuthorId,
                reporterId,
                reason != null ? reason : "OTHER",
                details != null ? details.trim() : ""
        );
    }

    public List<PostDto> getAllPosts(Long currentUserId) {
        List<Long> hiddenAuthorIds = currentUserId != null
                ? jdbcTemplate.queryForList("SELECT hidden_user_id FROM user_hidden_authors WHERE user_id = ?", Long.class, currentUserId)
                : List.of();

        List<PostDto> allPosts = postRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(post -> !hiddenAuthorIds.contains(post.getUser().getId()))
                .map(post -> mapToDto(post, currentUserId))
                .collect(Collectors.toList());

        if (currentUserId == null) {
            return allPosts;
        }

        List<PostDto> followingPosts = allPosts.stream()
                .filter(PostDto::isFollowingAuthor)
                .collect(Collectors.toList());

        List<PostDto> otherPosts = allPosts.stream()
                .filter(p -> !p.isFollowingAuthor())
                .collect(Collectors.toList());

        if (followingPosts.isEmpty()) {
            return allPosts;
        }

        List<PostDto> smartFeed = new ArrayList<>();
        int fIndex = 0;
        int oIndex = 0;

        while (fIndex < followingPosts.size() || oIndex < otherPosts.size()) {
            for (int i = 0; i < 3 && fIndex < followingPosts.size(); i++) {
                smartFeed.add(followingPosts.get(fIndex++));
            }
            if (oIndex < otherPosts.size()) {
                smartFeed.add(otherPosts.get(oIndex++));
            }
        }

        return smartFeed;
    }

    public List<PostDto> getUserPosts(Long userId, Long currentUserId) {
        return postRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(post -> mapToDto(post, currentUserId))
                .collect(Collectors.toList());
    }

    public boolean toggleLike(Long postId, Long userId) {
        Post post = postRepository.findById(postId).orElseThrow(() -> new RuntimeException("Post not found"));
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

        PostLike.PostLikeId likeId = new PostLike.PostLikeId(postId, userId);
        if (postLikeRepository.existsById(likeId)) {
            postLikeRepository.deleteById(likeId);
            return false;
        } else {
            postLikeRepository.save(new PostLike(post, user));
            return true;
        }
    }

    public long incrementShare(Long postId, Long userId) {
        String checkSql = "SELECT COUNT(*) FROM user_reposts WHERE user_id = ? AND post_id = ?";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, userId, postId);

        if (count == null || count == 0) {
            jdbcTemplate.update("INSERT INTO user_reposts (user_id, post_id) VALUES (?, ?)", userId, postId);
            jdbcTemplate.update("UPDATE posts SET shares_count = COALESCE(shares_count, 0) + 1 WHERE id = ?", postId);
        } else {
            jdbcTemplate.update("DELETE FROM user_reposts WHERE user_id = ? AND post_id = ?", userId, postId);
            jdbcTemplate.update("UPDATE posts SET shares_count = GREATEST(0, COALESCE(shares_count, 0) - 1) WHERE id = ?", postId);
        }

        String selectSql = "SELECT COALESCE(shares_count, 0) FROM posts WHERE id = ?";
        Long shares = jdbcTemplate.queryForObject(selectSql, Long.class, postId);

        return shares != null ? shares : 0L;
    }

    public List<PostDto> getUserReposts(Long userId, Long currentUserId) {
        String sql = "SELECT post_id FROM user_reposts WHERE user_id = ? ORDER BY created_at DESC";
        List<Long> postIds = jdbcTemplate.queryForList(sql, Long.class, userId);

        return postRepository.findAllById(postIds).stream()
                .map(post -> mapToDto(post, currentUserId))
                .collect(Collectors.toList());
    }

    public boolean toggleFollow(Long followerId, Long followingId) {
        if (followerId.equals(followingId)) return false;
        String checkSql = "SELECT COUNT(*) FROM user_follows WHERE follower_id = ? AND following_id = ?";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, followerId, followingId);
        if (count != null && count > 0) {
            jdbcTemplate.update("DELETE FROM user_follows WHERE follower_id = ? AND following_id = ?", followerId, followingId);
            return false;
        } else {
            jdbcTemplate.update("INSERT INTO user_follows (follower_id, following_id) VALUES (?, ?)", followerId, followingId);
            return true;
        }
    }
    public long[] getProfileStats(Long userId) {
        Long followers = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM user_follows WHERE following_id = ?", Long.class, userId);
        Long followings = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM user_follows WHERE follower_id = ?", Long.class, userId);
        Long totalLikes = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM post_likes pl JOIN posts p ON pl.post_id = p.id WHERE p.user_id = ?", Long.class, userId);
        return new long[]{
                followers != null ? followers : 0,
                followings != null ? followings : 0,
                totalLikes != null ? totalLikes : 0
        };
    }
    public CommentDto addComment(Long postId, Long userId, String content) {
        Post post = postRepository.findById(postId).orElseThrow(() -> new RuntimeException("Post not found"));
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        PostComment comment = new PostComment(post, user, content);
        postCommentRepository.save(comment);
        CommentDto commentDto = new CommentDto(comment.getId(), user.getUsername(), comment.getContent(), comment.getCreatedAt());
        if (user.getAvatarPath() != null) {
            commentDto.setAuthorAvatarPath(user.getAvatarPath());
        } else {
            commentDto.setAuthorAvatarPath("defavatar.png");
        }
        return commentDto;
    }
    private PostDto mapToDto(Post post, Long currentUserId) {
        long likesCount = postLikeRepository.countByPostId(post.getId());
        boolean likedByMe = currentUserId != null && postLikeRepository.existsByPostIdAndUserId(post.getId(), currentUserId);
        List commentDtos = post.getComments().stream()
                .map(c -> {
                    CommentDto cDto = new CommentDto(c.getId(), c.getUser().getUsername(), c.getContent(), c.getCreatedAt());
                    if (c.getUser() != null && c.getUser().getAvatarPath() != null) {
                        cDto.setAuthorAvatarPath(c.getUser().getAvatarPath());
                    } else {
                        cDto.setAuthorAvatarPath("defavatar.png");
                    }
                    return cDto;
                })
                .collect(Collectors.toList());
        boolean isFollowing = false;
        if (currentUserId != null && post.getUser() != null) {
            String followCheck = "SELECT COUNT(*) FROM user_follows WHERE follower_id = ? AND following_id = ?";
            Integer fCount = jdbcTemplate.queryForObject(followCheck, Integer.class, currentUserId, post.getUser().getId());
            isFollowing = fCount != null && fCount > 0;
        }
        String shareSql = "SELECT COALESCE(shares_count, 0) FROM posts WHERE id = ?";
        Long dbShares = jdbcTemplate.queryForObject(shareSql, Long.class, post.getId());
        long sharesCount = dbShares != null ? dbShares : 0;
        PostDto postDto = new PostDto(
                post.getId(),
                post.getUser().getUsername(),
                post.getUser().getId(),
                post.getContent(),
                post.getCreatedAt(),
                likesCount,
                likedByMe,
                commentDtos,
                sharesCount,
                commentDtos.size(),
                isFollowing
        );
        postDto.setImagePath(post.getImagePath());
        if (post.getUser() != null && post.getUser().getAvatarPath() != null) {
            postDto.setAuthorAvatarPath(post.getUser().getAvatarPath());
        } else {
            postDto.setAuthorAvatarPath("defavatar.png");
        }
        return postDto;
    }
    public void hideAuthor(Long userId, Long hiddenUserId) {
        if (userId.equals(hiddenUserId)) return;
        String checkSql = "SELECT COUNT(*) FROM user_hidden_authors WHERE user_id = ? AND hidden_user_id = ?";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, userId, hiddenUserId);
        if (count == null || count == 0) {
            jdbcTemplate.update("INSERT INTO user_hidden_authors (user_id, hidden_user_id) VALUES (?, ?)", userId, hiddenUserId);
        }
        jdbcTemplate.update("DELETE FROM user_follows WHERE follower_id = ? AND following_id = ?", userId, hiddenUserId);
    }
}