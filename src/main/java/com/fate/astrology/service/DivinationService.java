package com.fate.astrology.service;

import com.fate.astrology.dto.CardOfDayDto;
import com.fate.astrology.dto.UserHistoryResponse;
import com.fate.astrology.entity.Card;
import com.fate.astrology.entity.DivinationHistory;
import com.fate.astrology.entity.HistoryCard;
import com.fate.astrology.repository.CardRepository;
import com.fate.astrology.repository.DivinationHistoryRepository;
import com.fate.astrology.repository.HistoryCardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class DivinationService {

    private final CardRepository cardRepository;
    private final DivinationHistoryRepository divinationHistoryRepository;
    private final HistoryCardRepository historyCardRepository;
    private final AiService aiService;
    private final Random random = new Random();

    public DivinationService(CardRepository cardRepository,
                             DivinationHistoryRepository divinationHistoryRepository,
                             HistoryCardRepository historyCardRepository,
                             AiService aiService) {
        this.cardRepository = cardRepository;
        this.divinationHistoryRepository = divinationHistoryRepository;
        this.historyCardRepository = historyCardRepository;
        this.aiService = aiService;
    }

    @Transactional
    public Map<String, Object> performDivination(String sphereType, Integer cardCount, String userQuestion, Principal principal) {
        if (userQuestion == null || userQuestion.trim().isEmpty()) {
            throw new IllegalArgumentException("Вопрос не может быть пустым.");
        }

        List<Card> allCards = cardRepository.findAll();
        if (allCards.isEmpty()) {
            throw new IllegalStateException("Каталог карт в базе данных пуст.");
        }

        Collections.shuffle(allCards);
        List<Card> randomCards = new ArrayList<>();
        int targetCount = (cardCount != null && cardCount > 0) ? cardCount : 1;
        for (int i = 0; i < Math.min(targetCount, allCards.size()); i++) {
            randomCards.add(allCards.get(i));
        }

        List<CardOfDayDto> cardsMetaList = new ArrayList<>();
        StringBuilder promptCardsDescription = new StringBuilder();

        for (int i = 0; i < randomCards.size(); i++) {
            Card card = randomCards.get(i);
            boolean isDirect = random.nextBoolean();
            String positionStr = isDirect ? "direct" : "reversed";

            String dbMeaning = card.getInterpretations().stream()
                    .filter(interp -> interp.getPosition() != null && interp.getPosition().equalsIgnoreCase(positionStr))
                    .map(interp -> {
                        if (sphereType == null) return interp.getMeaningOther();
                        return switch (sphereType.toUpperCase()) {
                            case "LOVE" -> interp.getMeaningLove();
                            case "FINANCE" -> interp.getMeaningFinance();
                            case "CAREER" -> interp.getMeaningCareer();
                            case "HEALTH" -> interp.getMeaningHealth();
                            default -> interp.getMeaningOther();
                        };
                    })
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse("Влияние аркана скрыто в тумане.");

            CardOfDayDto dto = new CardOfDayDto();
            dto.setId(card.getId());
            dto.setCardName(card.getNameRu());
            dto.setDirect(isDirect);
            cardsMetaList.add(dto);

            String positionName = isDirect ? "Прямое положение" : "Перевернутое положение";
            promptCardsDescription.append(String.format("Карта %d — %s (%s):\nСмысл карты: %s\n\n",
                    (i + 1), card.getNameRu(), positionName, dbMeaning));
        }

        String readableSphereName = switch (sphereType != null ? sphereType.toUpperCase() : "OTHER") {
            case "LOVE" -> "Любовь и отношения";
            case "FINANCE" -> "Финансы и ресурсы";
            case "CAREER" -> "Карьера и самореализация";
            case "HEALTH" -> "Здоровье и внутреннее состояние";
            default -> "Общий жизненный путь";
        };

        String systemPrompt =
                "Ты — глубокий, честный и проницательный таролог. "
                        + "Твоя главная задача — дать точный ответ ИМЕННО НА ВОПРОС ПОЛЬЗОВАТЕЛЯ, учитывая его реальное эмоциональное состояние и ситуацию.\n"
                        + "Правила ответа:\n"
                        + "1. Если человеку тяжело, грустно, тревожно или он в кризисе — НЕ пиши, что он «счастлив» или «всё прекрасно». Признай его состояние, честно разбери причины через выпавшие карты и дай реалистичный, поддерживающий ответ.\n"
                        + "2. Если выпали сложные или перевёрнутые карты — говори об этом прямо, мягко и без прикрас, объясняя, от чего карта предостерегает.\n"
                        + "3. Используй базовые значения карт только как символический фундамент, но полностью адаптируй их под конкретный вопрос человека и сферу: " + readableSphereName + ".\n"
                        + "4. Пиши на чистом, грамотном, живом только РУССКОМ языке на «Вы», прозой (без стихов). Никаких шаблонных фраз, иностранных слов, иероглифов, звёздочек (**), решёток (#) и списков.\n"
                        + "5. Если не уверен в настроении вопроса пользователя, не акцентируй внимание на настоящем времени — сфокусируйся на развитии ситуации и практическом совете.";

        StringBuilder formatBlock = new StringBuilder();
        formatBlock.append("Соблюдай строго эту структуру ответа с пустыми строками между блоками (без квадратных скобок и без markdown-символов):\n\n");

        for (int i = 0; i < randomCards.size(); i++) {
            String positionName = cardsMetaList.get(i).isDirect() ? "Прямое положение" : "Перевёрнутое положение";
            String timeLabel = randomCards.size() == 3
                    ? (i == 0 ? "Прошлое — истоки ситуации" : i == 1 ? "Настоящее — суть происходящего" : "Будущее — вектор развития")
                    : "Главный ответ";

            formatBlock.append(String.format(
                    "Карта %d: %s (%s) · %s\n"
                            + "Здесь напиши 2–3 связных предложения о том, как именно этот аркан отвечает на вопрос человека с учётом его состояния.\n\n",
                    (i + 1), randomCards.get(i).getNameRu(), positionName, timeLabel
            ));
        }
        formatBlock.append("Итог расклада:\nЗдесь напиши честный, осмысленный вывод и практический совет на 2–3 предложения, напрямую отвечающий на вопрос пользователя.");

        String userPrompt = String.format(
                "Сфера расклада: %s\n"
                        + "Вопрос пользователя (ОБЯЗАТЕЛЬНО ОТТАЛКИВАЙСЯ ОТ НЕГО И ЕГО НАСТРОЕНИЯ): \"%s\"\n\n"
                        + "Выпавшие карты и их базовый символизм:\n%s\n"
                        + "%s",
                readableSphereName, userQuestion, promptCardsDescription.toString(), formatBlock.toString()
        );

        String aiResponse = aiService.askAi(systemPrompt, userPrompt, 950);

        if (aiResponse == null || aiResponse.trim().isEmpty()) {
            aiResponse = "Что-то пошло не так. Пожалуйста, повторите ритуал чуть позже.";
        }

        // Сохраняем структуру абзацев, убирая лишние пробелы в строках и случайные скобки
        aiResponse = aiResponse
                .replace("[", "")
                .replace("]", "")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\r\\n", "\n")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();

        String userEmail = (principal != null) ? principal.getName() : "anonymous@fate.com";
        DivinationHistory history = new DivinationHistory(userEmail, sphereType, targetCount, userQuestion, aiResponse);
        divinationHistoryRepository.save(history);

        for (int i = 0; i < cardsMetaList.size(); i++) {
            CardOfDayDto meta = cardsMetaList.get(i);
            HistoryCard historyCard = new HistoryCard(history.getId(), meta.getId(), (i + 1), meta.isDirect());
            historyCardRepository.save(historyCard);
        }

        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("cards", cardsMetaList);
        resultMap.put("aiResponse", aiResponse);
        resultMap.put("finalScore", random.nextInt(4) + 8);

        return resultMap;
    }

    @Transactional(readOnly = true)
    public List<UserHistoryResponse> getUserHistory(String email) {
        List<UserHistoryResponse> responseList = new ArrayList<>();
        List<DivinationHistory> histories = divinationHistoryRepository.findByUserEmailOrderByCreatedAtDesc(email);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

        for (DivinationHistory dh : histories) {
            String rawSphere = dh.getSphereType() != null ? dh.getSphereType().toUpperCase() : "OTHER";
            String readableSphere = "Общее знамение";
            if (rawSphere.contains("LOVE")) readableSphere = "Любовь";
            else if (rawSphere.contains("FINAN")) readableSphere = "Финансы";
            else if (rawSphere.contains("CAREER")) readableSphere = "Карьера";
            else if (rawSphere.contains("HEALTH")) readableSphere = "Здоровье";

            String title = String.format("%s · %d %s", readableSphere, dh.getCardCount(),
                    dh.getCardCount() == 1 ? "карта" : (dh.getCardCount() < 5 ? "карты" : "карт"));

            List<HistoryCard> historyCards = historyCardRepository.findByHistoryIdOrderByCardOrderAsc(dh.getId());
            List<UserHistoryResponse.HistoryCardDetail> cardDetails = new ArrayList<>();
            for (HistoryCard hc : historyCards) {
                String cardName = cardRepository.findById(hc.getCardId())
                        .map(Card::getNameRu)
                        .orElse("Тайный Аркан");
                cardDetails.add(new UserHistoryResponse.HistoryCardDetail(hc.getCardId(), cardName, hc.getIsDirect()));
            }
            String formattedDate = dh.getCreatedAt().format(formatter);
            responseList.add(new UserHistoryResponse(title, formattedDate, dh.getUserQuestion(), cardDetails, dh.getAiResponse()));
        }
        return responseList;
    }
}
