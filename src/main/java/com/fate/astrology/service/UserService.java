package com.fate.astrology.service;

import com.fate.astrology.dto.LoginRequest;
import com.fate.astrology.dto.RegistrationRequest;
import com.fate.astrology.entity.User;
import com.fate.astrology.entity.Role;
import com.fate.astrology.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // 1. РЕГИСТРАЦИЯ ПОЛЬЗОВАТЕЛЯ С ТОКЕНОМ И ШИФРОВАНИЕМ
    @Transactional
    public void registerNewUser(RegistrationRequest request, String token) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Пользователь с таким логином уже существует");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Пользователь с таким адресом почты уже зарегистрирован");
        }

        // Хешируем пароль через BCrypt перед записью в базу данных
        String securePasswordHash = passwordEncoder.encode(request.getPassword());

        User newUser = new User(request.getUsername(), request.getEmail(), securePasswordHash, Role.USER);
        newUser.setVerificationToken(token);
        newUser.setVerified(false); // По умолчанию аккаунт не подтвержден

        userRepository.save(newUser);
    }

    // 2. ПОДТВЕРЖДЕНИЕ АККАУНТА ПО ТОКЕНУ ИЗ ПИСЬМА
    @Transactional
    public void verifyUserToken(String token) {
        User user = userRepository.findByVerificationToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Связующий токен не найден или просрочен."));

        user.setVerified(true);
        user.setVerificationToken(null); // Удаляем токен после успешной активации

        userRepository.save(user);
    }

    // 3. АУТЕНТИФИКАЦИЯ (ВХОД) С ПРОВЕРКОЙ ХЕША
    @Transactional(readOnly = true)
    public User authenticateUser(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Неверный адрес почты или пароль"));

        // Метод matches проверяет сырой пароль из формы с хэшем из PostgreSQL
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Неверный адрес почты или пароль");
        }

        return user;
    }
}
