package com.fate.astrology.repository;

import com.fate.astrology.entity.Card;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {
    @Query(value = "SELECT * FROM cards ORDER BY RANDOM() LIMIT 1", nativeQuery = true)
    Optional<Card> findRandomCard();

    @Query(value = "SELECT * FROM cards ORDER BY RANDOM() LIMIT :limit", nativeQuery = true)
    List<Card> findRandomCards(@Param("limit") int limit);

    // Новый метод для Справочника
    @EntityGraph(attributePaths = {"interpretations"})
    @Query("SELECT c FROM Card c ORDER BY c.id ASC")
    List<Card> findAllWithInterpretations();
}
