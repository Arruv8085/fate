package com.fate.astrology.repository;

import com.fate.astrology.entity.PostLike;
import com.fate.astrology.entity.PostLike.PostLikeId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostLikeRepository extends JpaRepository<PostLike, PostLikeId> {
    long countByPostId(Long postId);
    boolean existsByPostIdAndUserId(Long postId, Long userId);
}
