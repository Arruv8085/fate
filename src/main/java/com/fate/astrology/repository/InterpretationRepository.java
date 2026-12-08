package com.fate.astrology.repository;

import com.fate.astrology.entity.Interpretation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InterpretationRepository extends JpaRepository<Interpretation, Long> {
    Optional<Interpretation> findByCardIdAndPosition(Long cardId, Integer position);

    Optional<Interpretation> findByCardIdAndPosition(Integer cardId, String position);
}