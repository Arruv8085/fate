package com.fate.astrology;

import tools.jackson.databind.ObjectMapper;
import com.fate.astrology.dto.CommentDto;
import com.fate.astrology.dto.LoginRequest;
import com.fate.astrology.dto.RegistrationRequest;
import com.fate.astrology.entity.Card;
import com.fate.astrology.entity.Interpretation;
import com.fate.astrology.entity.Role;
import com.fate.astrology.entity.User;
import com.fate.astrology.repository.CardRepository;
import com.fate.astrology.repository.UserRepository;
import com.fate.astrology.service.AiService;
import com.fate.astrology.service.DivinationService;
import com.fate.astrology.service.PostService;
import com.fate.astrology.service.UserService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FateApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private DivinationService divinationService;

    @Autowired
    private PostService postService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CardRepository cardRepository;

    @MockitoBean
    private AiService aiService;

    @MockitoBean
    private JavaMailSender javaMailSender;

    private MockHttpSession userSession;
    private MockHttpSession adminSession;

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @BeforeEach
    void setUp() {
        when(aiService.askAi(anyString(), anyString(), anyInt())).thenReturn("Тестовое предсказание звезд.");
        when(aiService.getZodiacPrediction(anyString())).thenReturn("Благоприятный день для новых начинаний.");

        String userEmail = "testuser@fate.ru";
        if (userRepository.findByEmail(userEmail).isEmpty()) {
            User user = new User();
            user.setEmail(userEmail);
            user.setUsername("TestUser");
            user.setPasswordHash("hashed_password");
            user.setRole(Role.USER);
            user.setVerified(true);
            userRepository.save(user);
        }
        userSession = new MockHttpSession();
        userSession.setAttribute("userEmail", userEmail);

        String adminEmail = "admin@fate.ru";
        if (userRepository.findByEmail(adminEmail).isEmpty()) {
            User admin = new User();
            admin.setEmail(adminEmail);
            admin.setUsername("AdminUser");
            admin.setPasswordHash("hashed_password");
            admin.setRole(Role.ADMIN);
            admin.setVerified(true);
            userRepository.save(admin);
        }
        adminSession = new MockHttpSession();
        adminSession.setAttribute("userEmail", adminEmail);
    }

    // =========================================================================
    // 1. SMOKE-ТЕСТЫ МАРШРУТОВ И БЕЗОПАСНОСТИ
    // =========================================================================

    @Test
    @DisplayName("Smoke: Контекст Spring Boot успешно загружается")
    void contextLoads() {
    }

    @Test
    @DisplayName("Smoke: Страница входа /login доступна (HTTP 200)")
    void loginPageShouldReturnOk() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Smoke: Страница регистрации /register доступна (HTTP 200)")
    void registerPageShouldReturnOk() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Безопасность: Неавторизованный гость перенаправляется на /login")
    void guestShouldBeRedirectedToLoginFromProtectedPages() throws Exception {
        mockMvc.perform(get("/main")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/divination")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/encyclopedia")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/profile")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/feed")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
    }

    @Test
    @DisplayName("Smoke: Основные страницы открываются для авторизованного пользователя")
    void protectedPagesShouldLoadForAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/main").session(userSession)).andExpect(status().isOk());
        mockMvc.perform(get("/divination").session(userSession)).andExpect(status().isOk());
        mockMvc.perform(get("/encyclopedia").session(userSession)).andExpect(status().isOk());
        mockMvc.perform(get("/profile").session(userSession)).andExpect(status().isOk());
        mockMvc.perform(get("/feed").session(userSession)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Безопасность: Админ-панель доступна только пользователю с ролью ADMIN")
    void adminPageShouldBeRestrictedAndAccessibleOnlyForAdmin() throws Exception {
        mockMvc.perform(get("/admin").session(userSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/main"));

        mockMvc.perform(get("/admin").session(adminSession))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Smoke: Выход из системы перенаправляет на /login")
    void logoutShouldRedirectToLogin() throws Exception {
        mockMvc.perform(get("/logout").session(userSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    // =========================================================================
    // 2. ПРОВЕРКА ВАЛИДНОСТИ ПОЛЕЙ (ДЛИНА, СИМВОЛЫ, ПУСТЫЕ ЗНАЧЕНИЯ)
    // =========================================================================

    @Test
    @DisplayName("Валидация: Логин короче 2 и длиннее 50 символов отклоняется")
    void registrationUsernameLengthValidation() {
        RegistrationRequest shortName = new RegistrationRequest();
        shortName.setUsername("A");
        shortName.setEmail("valid@fate.ru");
        shortName.setPassword("Pass123!");

        Set<ConstraintViolation<RegistrationRequest>> violationsShort = validator.validate(shortName);
        assertFalse(violationsShort.isEmpty(), "Логин из 1 символа не должен проходить валидацию");

        RegistrationRequest longName = new RegistrationRequest();
        longName.setUsername("A".repeat(51));
        longName.setEmail("valid@fate.ru");
        longName.setPassword("Pass123!");

        Set<ConstraintViolation<RegistrationRequest>> violationsLong = validator.validate(longName);
        assertFalse(violationsLong.isEmpty(), "Логин длиннее 50 символов не должен проходить валидацию");
    }

    @Test
    @DisplayName("Валидация: Пароль короче 6 символов отклоняется, пароль со спецсимволами и латиницей принимается")
    void registrationPasswordValidation() {
        RegistrationRequest shortPass = new RegistrationRequest();
        shortPass.setUsername("TarotMaster");
        shortPass.setEmail("master@fate.ru");
        shortPass.setPassword("12345");

        assertFalse(validator.validate(shortPass).isEmpty(), "Пароль короче 6 символов должен отклоняться");

        RegistrationRequest validComplexPass = new RegistrationRequest();
        validComplexPass.setUsername("TarotMaster");
        validComplexPass.setEmail("master@fate.ru");
        validComplexPass.setPassword("Qwerty_2026!@#");

        assertTrue(validator.validate(validComplexPass).isEmpty(), "Пароль с латиницей и спецсимволами должен приниматься");
    }

    @Test
    @DisplayName("Валидация: Некорректный формат Email отклоняется при входе и регистрации")
    void emailFormatValidation() {
        LoginRequest badEmail = new LoginRequest();
        badEmail.setEmail("not-an-email.ru");
        badEmail.setPassword("secret123");

        assertFalse(validator.validate(badEmail).isEmpty(), "Email без @ не должен проходить валидацию");
    }

    @Test
    @DisplayName("Валидация API: Пустой вопрос к картам возвращает 400 Bad Request")
    void askDivinationEmptyQuestionValidation() throws Exception {
        String emptyQuestionJson = objectMapper.writeValueAsString(Map.of("question", "   "));
        mockMvc.perform(post("/api/divination/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emptyQuestionJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.response").value("Сформулируйте Ваш вопрос, чтобы карты могли дать ответ."));
    }
    @Test
    @DisplayName("Валидация длины поста: Текст длиннее лимита (1200 символов) автоматически обрезается")
    void postContentLengthTruncation() {
        User author = new User("Author", "author@fate.ru", "hash", Role.USER);
        author.setVerified(true);
        author = userRepository.save(author);
        postService.setMaxPostLength(1200);
        String hugeText = "С".repeat(1500);
        var createdPost = postService.createPost(author.getId(), hugeText);
        assertEquals(1200, createdPost.getContent().length(), "Пост должен быть обрезан ровно до 1200 символов");
    }
    // =========================================================================
// 3. ПРОВЕРКА ВОЗВРАЩАЕМЫХ ЗНАЧЕНИЙ ОТДЕЛЬНЫХ ФУНКЦИЙ (СЕРВИСОВ)
// =========================================================================
    @Test
    @DisplayName("Функция UserService: Регистрация, верификация токена и аутентификация возвращают корректного User")
    void userServiceLifecycleReturnsExpectedValues() {
        RegistrationRequest req = new RegistrationRequest();
        req.setUsername("Luna");
        req.setEmail("luna@fate.ru");
        req.setPassword("StarLight99!");
        userService.registerNewUser(req, "verify-uuid-777");
        User saved = userRepository.findByEmail("luna@fate.ru").orElseThrow();
        assertFalse(saved.isVerified(), "Новый пользователь должен быть неподтвержденным");
        assertNotEquals("StarLight99!", saved.getPasswordHash(), "Пароль должен храниться в зашифрованном виде");
        userService.verifyUserToken("verify-uuid-777");
        User verified = userRepository.findByEmail("luna@fate.ru").orElseThrow();
        assertTrue(verified.isVerified(), "После верификации флаг isVerified должен стать true");
        assertNull(verified.getVerificationToken(), "Токен должен очиститься");
        LoginRequest login = new LoginRequest();
        login.setEmail("luna@fate.ru");
        login.setPassword("StarLight99!");
        User loggedIn = userService.authenticateUser(login);
        assertEquals("Luna", loggedIn.getUsername());
        assertEquals(Role.USER, loggedIn.getRole());
    }
    @Test
    @DisplayName("Функция DivinationService.performDivination: Возвращает выбранное кол-во карт, ответ ИИ и оценку")
    void performDivinationReturnsCorrectStructureAndValues() {
        Card card = new Card();
        card.setNameRu("Звезда");
        card.setArcanaType("Старший");

        Interpretation interpretation = new Interpretation();
        interpretation.setCard(card);
        interpretation.setPosition("direct");
        interpretation.setMeaningLove("Надежда и гармония в чувствах.");
        interpretation.setWeightLove(10);
        interpretation.setWeightFinance(5);
        interpretation.setWeightCareer(5);
        interpretation.setWeightHealth(5);
        interpretation.setWeightOther(5);
        card.getInterpretations().add(interpretation);
        cardRepository.save(card);

        when(aiService.askAi(anyString(), anyString(), anyInt()))
                .thenReturn("Карта Звезда сулит исполнение заветного желания.");

        Principal principal = () -> "luna@fate.ru";
        Map<String, Object> result = divinationService.performDivination("LOVE", 1, "Что ждет в любви?", principal);

        assertNotNull(result);
        var cards = (java.util.Collection<?>) result.get("cards");
        assertEquals(1, cards.size(), "Должна вернуться ровно 1 карта");
        assertEquals("Карта Звезда сулит исполнение заветного желания.", result.get("aiResponse"));

        int score = (int) result.get("finalScore");
        assertTrue(score >= 8 && score <= 11, "Итоговый балл расклада должен быть в диапазоне от 8 до 11");
    }

    @Test
    @DisplayName("Функция PostService: Лайки, комментарии и подписки корректно меняют счетчики")
    void postServiceInteractionsReturnAccurateCounts() {
        User u1 = userRepository.save(new User("UserOne", "u1@fate.ru", "hash", Role.USER));
        User u2 = userRepository.save(new User("UserTwo", "u2@fate.ru", "hash", Role.USER));

        var post = postService.createPost(u1.getId(), "Мой первый расклад сегодня!");

        boolean liked = postService.toggleLike(post.getId(), u2.getId());
        assertTrue(liked, "Первый вызов toggleLike должен вернуть true");

        CommentDto comment = postService.addComment(post.getId(), u2.getId(), "Очень точный расклад!");
        assertEquals("UserTwo", comment.getAuthorName());
        assertEquals("Очень точный расклад!", comment.getContent());

        boolean followed = postService.toggleFollow(u2.getId(), u1.getId());
        assertTrue(followed, "Подписка должна вернуть true");

        long[] stats = postService.getProfileStats(u1.getId());
        assertEquals(1L, stats[0], "У UserOne должен быть 1 подписчик");
        assertEquals(1L, stats[2], "У UserOne должен быть 1 полученный лайк");
    }

    @Test
    @DisplayName("API входа: Забаненный пользователь получает статус 403 Forbidden")
    void bannedUserLoginReturnsForbidden() throws Exception {
        RegistrationRequest req = new RegistrationRequest();
        req.setUsername("BadUser");
        req.setEmail("banned@fate.ru");
        req.setPassword("Pass12345");
        userService.registerNewUser(req, "tok-ban");
        userService.verifyUserToken("tok-ban");
        User bannedUser = userRepository.findByEmail("banned@fate.ru").orElseThrow();
        bannedUser.setBanned(true);
        userRepository.save(bannedUser);
        LoginRequest loginReq = new LoginRequest();
        loginReq.setEmail("banned@fate.ru");
        loginReq.setPassword("Pass12345");
        String loginPayload = objectMapper.writeValueAsString(loginReq);
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.ошибка").value("Ваш аккаунт заблокирован."));
    }
}