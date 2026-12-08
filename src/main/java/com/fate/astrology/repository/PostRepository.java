package com.fate.astrology.repository;

import com.fate.astrology.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {
    // Получить все посты, отсортированные по новизне
    List<Post> findAllByOrderByCreatedAtDesc();

    // Получить посты конкретного пользователя для "стены"
    List<Post> findAllByUserIdOrderByCreatedAtDesc(Long userId);
}
