package com.fate.astrology.repository;

import com.fate.astrology.entity.DivinationHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DivinationHistoryRepository extends JpaRepository<DivinationHistory, Long> {
    List<DivinationHistory> findByUserEmailOrderByCreatedAtDesc(String userEmail);
}
