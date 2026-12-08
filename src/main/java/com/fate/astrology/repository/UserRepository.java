package com.fate.astrology.repository;

import com.fate.astrology.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Поиск пользователя по адресу почты для экрана «Вход» и валидации
    Optional<User> findByEmail(String email);

    // Проверка занятости логина при регистрации
    boolean existsByUsername(String username);

    // Проверка занятости почты при регистрации
    boolean existsByEmail(String email);

    // Поиск пользователя по имени (логину)
    Optional<User> findByUsername(String username);

    // Поиск пользователя по токену для подтверждения ссылки из письма (Дубликат findByEmail удален)
    Optional<User> findByVerificationToken(String token);

}
