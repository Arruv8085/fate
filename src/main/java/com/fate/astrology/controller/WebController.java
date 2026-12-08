package com.fate.astrology.controller;

import com.fate.astrology.dto.EncyclopediaCardDto;
import com.fate.astrology.entity.Card;
import com.fate.astrology.entity.Interpretation;
import com.fate.astrology.entity.User;
import com.fate.astrology.repository.CardRepository;
import com.fate.astrology.repository.UserRepository;
import com.fate.astrology.service.AiService;
import com.fate.astrology.service.DivinationService;
import com.fate.astrology.service.PostService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.security.Principal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.nio.file.Paths;

@Controller
public class WebController {

    private final DivinationService divinationService;
    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final PostService postService;
    private final AiService aiService;

    private final ConcurrentHashMap dailyCardAiCache = new ConcurrentHashMap();

    public WebController(DivinationService divinationService,
                         CardRepository cardRepository,
                         UserRepository userRepository,
                         PostService postService,
                         AiService aiService) {
        this.divinationService = divinationService;
        this.cardRepository = cardRepository;
        this.userRepository = userRepository;
        this.postService = postService;
        this.aiService = aiService;
    }

    private String resolveDisplayName(User user, String email) {
        if (user != null && user.getUsername() != null && !user.getUsername().isBlank()) {
            String uname = user.getUsername().trim();
            int atIndex = uname.indexOf('@');
            return atIndex > 0 ? uname.substring(0, atIndex) : uname;
        }
        if (email != null) {
            int atIndex = email.indexOf('@');
            return atIndex > 0 ? email.substring(0, atIndex) : email;
        }
        return "Пользователь";
    }

    @jakarta.annotation.PostConstruct
    public void autoGenerateLoreOnStartup() {
        new Thread(() -> {
            try {
                Thread.sleep(15000);
                aiService.generateDailyZodiacCache();
                generateAllCardsLore();
            } catch (Exception e) {
                System.err.println("Ошибка в фоновой задаче: " + e.getMessage());
            }
        }).start();
    }

    @GetMapping("/main")
    @SuppressWarnings("unchecked")
    public String showMainPage(Model model, HttpSession session) {
        String finalEmail = (String) session.getAttribute("userEmail");
        if (finalEmail == null) {
            return "redirect:/login";
        }

        User currentUser = userRepository.findByEmail(finalEmail).orElse(null);
        model.addAttribute("currentUser", currentUser);

        var dailyCardData = (Map) session.getAttribute("dailyCardData");

        if (dailyCardData == null) {
            Card dailyCard = cardRepository.findRandomCard().orElse(null);
            Long cardId = dailyCard != null ? dailyCard.getId() : 10L;
            String cardName = dailyCard != null ? dailyCard.getNameRu() : "Колесо Фортуны";
            String arcanaType = (dailyCard != null && "Старший".equalsIgnoreCase(dailyCard.getArcanaType()))
                    ? "STARCHIE" : "MLADSHIE";

            String cacheKey = cardId + "_" + LocalDate.now();
            String aiPrediction = (String) dailyCardAiCache.get(cacheKey);

            if (aiPrediction == null) {
                String systemPrompt = "Вы — мудрый предсказатель. " +
                        "Отвечайте ТОЛЬКО на русском языке связным текстом, БЕЗ нумерации, БЕЗ списков и БЕЗ цифр. " +
                        "Напишите предсказание 'Карта дня' в 2-3 емких, красивых предложениях (около 180-250 символов). " +
                        "Раскройте энергию карты и дайте мягкий совет.";

                String userPrompt = "Выпала карта дня: «" + cardName + "» (прямое положение). Напиши послание на сегодня.";

                String rawPrediction = aiService.askAi(systemPrompt, userPrompt, 140);

                if (rawPrediction != null && !rawPrediction.trim().isEmpty()) {
                    String cleaned = rawPrediction.replaceAll("(^|\\s)\\d+\\.\\s*", " ").replaceAll("\\s+", " ").trim();
                    String[] sentences = cleaned.split("(?<=[.!?])\\s+");
                    aiPrediction = Arrays.stream(sentences).limit(3).collect(Collectors.joining(" ")).trim();
                    if (!aiPrediction.isEmpty()) {
                        dailyCardAiCache.put(cacheKey, aiPrediction);
                    }
                }
            }

            if (aiPrediction == null || aiPrediction.isEmpty()) {
                aiPrediction = "Сегодня энергия карты «" + cardName + "» открывает перед вами новые горизонты и помогает увидеть суть происходящего. " +
                        "Прислушивайтесь к своей интуиции и не спешите с выводами, позволяя событиям развиваться естественно.";
            }

            var newCardMap = new HashMap();
            newCardMap.put("id", cardId);
            newCardMap.put("direct", true);
            newCardMap.put("arcanaType", arcanaType);
            newCardMap.put("cardName", cardName);
            newCardMap.put("shortPrediction", aiPrediction);
            newCardMap.put("keywords", "Предсказание · Энергия дня · Путь");

            session.setAttribute("dailyCardData", newCardMap);
            dailyCardData = newCardMap;
        }

        model.addAttribute("card", dailyCardData);
        var horoscopesMap = new HashMap();
        String[] signs = {"ARIES", "TAURUS", "GEMINI", "CANCER", "LEO", "VIRGO",
                "LIBRA", "SCORPIO", "SAGITTARIUS", "CAPRICORN", "AQUARIUS", "PISCES"};
        for (String sign : signs) {
            horoscopesMap.put(sign, aiService.getZodiacPrediction(sign));
        }
        model.addAttribute("horoscopes", horoscopesMap);

        model.addAttribute("username", resolveDisplayName(currentUser, finalEmail));
        model.addAttribute("userEmail", finalEmail);

        return "main";
    }

    @GetMapping("/divination")
    public String showDivinationPage(Model model, HttpSession session) {
        String finalEmail = (String) session.getAttribute("userEmail");
        if (finalEmail == null) {
            return "redirect:/login";
        }

        User currentUser = userRepository.findByEmail(finalEmail).orElse(null);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("username", resolveDisplayName(currentUser, finalEmail));
        model.addAttribute("userEmail", finalEmail);
        model.addAttribute("result", null);

        return "divination";
    }
    @Configuration
    public class WebConfig implements WebMvcConfigurer {
        @Override
        public void addResourceHandlers(ResourceHandlerRegistry registry) {
            String uploadPath = Paths.get("uploads").toAbsolutePath().toUri().toString();
            registry.addResourceHandler("/uploads/**")
                    .addResourceLocations(uploadPath);
        }
    }
    @PostMapping("/divination/predict")
    public String handleDivinationPredict(@RequestParam("cardCount") int cardCount,
                                          @RequestParam("sphereType") String sphereType,
                                          @RequestParam("userQuestion") String question,
                                          Model model,
                                          HttpSession session) {

        String sessionEmail = (String) session.getAttribute("userEmail");
        if (sessionEmail == null) {
            return "redirect:/login";
        }

        User currentUser = userRepository.findByEmail(sessionEmail).orElse(null);
        String displayName = resolveDisplayName(currentUser, sessionEmail);

        try {
            Principal dummyPrincipal = () -> sessionEmail;
            var divinationResult = divinationService.performDivination(
                    sphereType,
                    cardCount,
                    question,
                    dummyPrincipal
            );

            model.addAttribute("currentUser", currentUser);
            model.addAttribute("username", displayName);
            model.addAttribute("userEmail", sessionEmail);
            model.addAttribute("result", divinationResult);
            model.addAttribute("selectedCount", cardCount);
            model.addAttribute("selectedSphere", sphereType);
            model.addAttribute("userQuestion", question);

        } catch (Exception e) {
            model.addAttribute("currentUser", currentUser);
            model.addAttribute("errorMessage", "Не удалось прочесть знамение звезд: " + e.getMessage());
            model.addAttribute("username", displayName);
            model.addAttribute("userEmail", sessionEmail);
            model.addAttribute("result", null);
            model.addAttribute("selectedCount", cardCount);
            model.addAttribute("selectedSphere", sphereType);
            model.addAttribute("userQuestion", question);
        }

        return "divination";
    }

    @GetMapping("/encyclopedia")
    @SuppressWarnings("unchecked")
    public String showEncyclopediaPage(Model model, HttpSession session) {
        String finalEmail = (String) session.getAttribute("userEmail");
        if (finalEmail == null) {
            return "redirect:/login";
        }

        User currentUser = userRepository.findByEmail(finalEmail).orElse(null);
        model.addAttribute("currentUser", currentUser);

        var cards = cardRepository.findAllWithInterpretations();
        var dtoList = new ArrayList();

        for (Card c : cards) {
            String nameLower = c.getNameRu() != null ? c.getNameRu().toLowerCase() : "";
            String suit = "MAJOR";
            String arcanaString = "Старший".equalsIgnoreCase(c.getArcanaType()) ? "STARCHIE" : "MLADSHIE";
            if (nameLower.contains("жезл")) suit = "WANDS";
            else if (nameLower.contains("кубк")) suit = "CUPS";
            else if (nameLower.contains("меч")) suit = "SWORDS";
            else if (nameLower.contains("пентакл")) suit = "PENTACLES";
            Interpretation direct = c.getInterpretations().stream()
                    .filter(i -> "direct".equalsIgnoreCase(i.getPosition()))
                    .findFirst().orElse(null);
            Interpretation reversed = c.getInterpretations().stream()
                    .filter(i -> "reversed".equalsIgnoreCase(i.getPosition()))
                    .findFirst().orElse(null);
            EncyclopediaCardDto dto = new EncyclopediaCardDto();
            dto.setId(c.getId());
            dto.setNameRu(c.getNameRu());
            dto.setArcanaType(arcanaString);
            dto.setSuit(suit);
            dto.setDescription(direct != null && direct.getMeaningOther() != null
                    ? direct.getMeaningOther() : "Описание скрыто в тумане...");
            dto.setKeywords(c.getKeywords() != null && !c.getKeywords().isBlank()
                    ? c.getKeywords() : "Тайна · Судьба · Путь");
            dto.setAstrology(c.getAstrology() != null && !c.getAstrology().isBlank()
                    ? c.getAstrology() : "Аркан Вселенной");
            dto.setSymbolism(c.getSymbolism() != null && !c.getSymbolism().isBlank()
                    ? c.getSymbolism() : "Глубокий символизм этого Аркана раскрывает скрытые грани человеческой души и направляет ищущего к истине.");
            dto.setAdvice(c.getAdvice() != null && !c.getAdvice().isBlank()
                    ? c.getAdvice() : "Доверьтесь потоку событий и прислушайтесь к внутреннему голосу.");
            dto.setWarning(c.getWarning() != null && !c.getWarning().isBlank()
                    ? c.getWarning() : "Остерегайтесь поспешных выводов и иллюзий.");
            dto.setDirectOther(direct != null && direct.getMeaningOther() != null ? direct.getMeaningOther() : "Нет данных");
            dto.setDirectLove(direct != null && direct.getMeaningLove() != null ? direct.getMeaningLove() : "Нет данных");
            dto.setDirectCareer(direct != null && direct.getMeaningCareer() != null ? direct.getMeaningCareer() : "Нет данных");
            dto.setDirectFinance(direct != null && direct.getMeaningFinance() != null ? direct.getMeaningFinance() : "Нет данных");
            dto.setDirectHealth(direct != null && direct.getMeaningHealth() != null ? direct.getMeaningHealth() : "Нет данных");
            dto.setReversedOther(reversed != null && reversed.getMeaningOther() != null ? reversed.getMeaningOther() : "Нет данных");
            dto.setReversedLove(reversed != null && reversed.getMeaningLove() != null ? reversed.getMeaningLove() : "Нет данных");
            dto.setReversedCareer(reversed != null && reversed.getMeaningCareer() != null ? reversed.getMeaningCareer() : "Нет данных");
            dto.setReversedFinance(reversed != null && reversed.getMeaningFinance() != null ? reversed.getMeaningFinance() : "Нет данных");
            dto.setReversedHealth(reversed != null && reversed.getMeaningHealth() != null ? reversed.getMeaningHealth() : "Нет данных");
            dtoList.add(dto);
        }
        model.addAttribute("username", resolveDisplayName(currentUser, finalEmail));
        model.addAttribute("userEmail", finalEmail);
        model.addAttribute("encyclopediaCards", dtoList);
        return "encyclopedia";
    }
    @GetMapping("/generate-lore")
    @ResponseBody
    public String generateAllCardsLore() {
        var allCards = cardRepository.findAll();
        int updated = 0;
        for (Card card : allCards) {
            if (card.getSymbolism() == null || card.getSymbolism().isBlank()) {
                String prompt = "Напиши краткую справку для карты Таро «" + card.getNameRu() + "». " +
                        "Верни ответ строго в 5 коротких блоках, разделённых символом '|||', БЕЗ звёздочек (**), БЕЗ заголовков и БЕЗ списков: " +
                        "1) 3 ключевых слова через точку (Пример: Тайна · Интуиция · Мудрость) ||| " +
                        "2) Астрологическое соответствие в 2-4 слова (Пример: Луна · Стихия Воды) ||| " +
                        "3) Краткое описание символизма карты ровно в 2-3 предложения ||| " +
                        "4) Практический совет карты в 1-2 предложения ||| " +
                        "5) Предупреждение карты в 1-2 предложения.";

                String response = aiService.askAi("Ты — лаконичный мастер Таро. Отвечай строго по шаблону без markdown на русском языке.", prompt, 550);
                if (response != null && response.contains("|||")) {
                    String[] parts = response.replace("**", "").split(Pattern.quote("|||"));
                    if (parts.length >= 5) {
                        card.setKeywords(parts[0].trim());
                        card.setAstrology(parts[1].trim());
                        card.setSymbolism(parts[2].trim());
                        card.setAdvice(parts[3].trim());
                        card.setWarning(parts[4].trim());
                        cardRepository.save(card);
                        updated++;
                    }
                }
            }
        }
        return "Готово! Обновлено карт: " + updated + " из " + allCards.size();
    }

    @GetMapping("/profile")
    public String showUserProfilePage(@RequestParam(value = "id", required = false) Long targetId, Model model, HttpSession session) {
        String finalEmail = (String) session.getAttribute("userEmail");
        if (finalEmail == null) {
            return "redirect:/login";
        }
        User currentUser = userRepository.findByEmail(finalEmail).orElse(null);
        if (currentUser == null) {
            return "redirect:/login";
        }
        User profileUser = (targetId == null) ? currentUser : userRepository.findById(targetId).orElse(currentUser);
        String formattedDate = "31.10.2026";
        if (profileUser.getCreatedAt() != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
            formattedDate = profileUser.getCreatedAt().format(formatter);
        }
        var realHistory = divinationService.getUserHistory(profileUser.getEmail());
        long divinationsCount = realHistory != null ? realHistory.size() : 0;
        long[] stats = postService.getProfileStats(profileUser.getId());
        boolean isFollowing = false;
        if (!currentUser.getId().equals(profileUser.getId())) {
            var targetPosts = postService.getUserPosts(profileUser.getId(), currentUser.getId());
            if (targetPosts != null && !targetPosts.isEmpty()) {
                isFollowing = targetPosts.get(0).isFollowingAuthor();
            }
        }
        model.addAttribute("username", resolveDisplayName(currentUser, finalEmail));
        model.addAttribute("userEmail", finalEmail);
        model.addAttribute("regDate", formattedDate);
        model.addAttribute("totalDivinations", divinationsCount);
        model.addAttribute("historyRecords", realHistory);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("profileUser", profileUser);
        model.addAttribute("myPosts", postService.getUserPosts(profileUser.getId(), currentUser.getId()));
        model.addAttribute("myReposts", postService.getUserReposts(profileUser.getId(), currentUser.getId()));
        model.addAttribute("followersCount", Arrays.stream(stats).findFirst().orElse(0L));
        model.addAttribute("followingCount", Arrays.stream(stats).skip(1).findFirst().orElse(0L));
        model.addAttribute("totalReceivedLikes", Arrays.stream(stats).skip(2).findFirst().orElse(0L));
        model.addAttribute("isFollowing", isFollowing);
        return "profile";
    }
    @GetMapping("/api/zodiac/{sign}")
    @ResponseBody
    public Map getZodiacHoroscope(@PathVariable("sign") String sign) {
        String prediction = aiService.getZodiacPrediction(sign);
        return Map.of("prediction", prediction);
    }
    @GetMapping("/feed")
    public String showFeed(Model model, HttpSession session) {
        String finalEmail = (String) session.getAttribute("userEmail");
        if (finalEmail == null) {
            return "redirect:/login";
        }
        User currentUser = userRepository.findByEmail(finalEmail).orElse(null);
        Long currentUserId = currentUser != null ? currentUser.getId() : null;
        model.addAttribute("username", resolveDisplayName(currentUser, finalEmail));
        model.addAttribute("userEmail", finalEmail);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("posts", postService.getAllPosts(currentUserId));
        return "feed";
    }
    @PostMapping("/posts/create")
    public String createPost(@RequestParam("content") String content,
                             @RequestParam(value = "image", required = false) org.springframework.web.multipart.MultipartFile image,
                             HttpSession session) {
        System.out.println("СОЗДАНИЕ ПОСТА");
        System.out.println("Текст: " + content);
        System.out.println("Файл image: " + (image == null ? "NULL" : image.getOriginalFilename() + " (size=" + image.getSize() + ", type=" + image.getContentType() + ")"));

        String finalEmail = (String) session.getAttribute("userEmail");
        if (finalEmail == null) {
            return "redirect:/login";
        }
        User currentUser = userRepository.findByEmail(finalEmail).orElse(null);
        if (currentUser != null && content != null && !content.trim().isEmpty()) {
            String savedFileName = null;
            try {
                if (image != null && !image.isEmpty()) {
                    String contentType = image.getContentType();
                    if (contentType != null && contentType.startsWith("image/")) {
                        String orig = image.getOriginalFilename();
                        String ext = (orig != null && orig.contains(".")) ? orig.substring(orig.lastIndexOf(".")) : ".jpg";
                        savedFileName = "post_" + java.util.UUID.randomUUID() + ext;

                        java.nio.file.Path dir = java.nio.file.Paths.get("uploads/posts").toAbsolutePath();
                        java.nio.file.Files.createDirectories(dir);
                        java.nio.file.Path targetFile = dir.resolve(savedFileName);
                        java.nio.file.Files.copy(image.getInputStream(), targetFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

                        System.out.println("Файл сохранён по пути: " + targetFile);
                    } else {
                        System.out.println("Неподдерживаемый тип файла: " + contentType);
                    }
                }
            } catch (Exception e) {
                System.err.println("Ошибка сохранения фото поста: " + e.getMessage());
                e.printStackTrace();
            }

            postService.createPost(currentUser.getId(), content.trim(), savedFileName);
        }
        return "redirect:/feed";
    }

    @GetMapping("/logout")
    public String handleLogout(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login";
    }
}