package com.fate.astrology.repository;

import com.fate.astrology.entity.HistoryCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface HistoryCardRepository extends JpaRepository<HistoryCard, Long> {
    List<HistoryCard> findByHistoryIdOrderByCardOrderAsc(Long historyId);
}
