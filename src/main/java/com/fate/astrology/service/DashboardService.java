package com.fate.astrology.service;

import com.fate.astrology.dto.CardOfDayDto;
import com.fate.astrology.dto.MainDashboardResponse;
import com.fate.astrology.entity.Card;
import com.fate.astrology.entity.Interpretation;
import com.fate.astrology.repository.CardRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DashboardService {

    private final CardRepository cardRepository;
    private final AiService aiService;
    private final Random random = new Random();
    private final Map<String, Object> dailyCache = new ConcurrentHashMap<>();

    private static final List<String> ZODIAC_SIGNS = Arrays.asList(
            "ARIES", "TAURUS", "GEMINI", "CANCER", "LEO", "VIRGO",
            "LIBRA", "SCORPIO", "SAGITTARIUS", "CAPRICORN", "AQUARIUS", "PISCES"
    );

    public DashboardService(CardRepository cardRepository, AiService aiService) {
        this.cardRepository = cardRepository;
        this.aiService = aiService;
    }

    @Transactional(readOnly = true)
    public MainDashboardResponse getDashboardData(String username) {
        if (!dailyCache.containsKey("cardOfDay") || !dailyCache.containsKey("horoscopes")) {
            forceUpdateDailyForecasts();
        }

        // Подтягиваем свежие сгенерированные гороскопы из AiService, если они уже готовы
        Map<String, String> freshHoroscopes = new HashMap<>();
        for (String sign : ZODIAC_SIGNS) {
            freshHoroscopes.put(sign, aiService.getZodiacPrediction(sign));
        }

        MainDashboardResponse response = new MainDashboardResponse();
        response.setUsername(username);
        response.setCardOfDay((CardOfDayDto) dailyCache.get("cardOfDay"));
        response.setHoroscopes(freshHoroscopes);

        return response;
    }

    @Scheduled(cron = "0 0 0 * * ?")
    @Transactional(readOnly = true)
    public void forceUpdateDailyForecasts() {
        CardOfDayDto cardOfDayDto = new CardOfDayDto();

        try {
            Optional<Card> cardOpt = cardRepository.findRandomCard();
            if (cardOpt.isPresent()) {
                Card card = cardOpt.get();
                cardOfDayDto.setId(card.getId());
                cardOfDayDto.setCardName(card.getNameRu());
                cardOfDayDto.setArcanaType(
                        (card.getArcanaType() != null && (card.getArcanaType().equalsIgnoreCase("Старший") || card.getArcanaType().equalsIgnoreCase("STARCHIE")))
                                ? "STARCHIE" : "MLADSHIE"
                );
                boolean isDirect = random.nextBoolean();
                cardOfDayDto.setDirect(isDirect);
                String targetPosition = isDirect ? "direct" : "reversed";

                String dbMeaning = card.getInterpretations().stream()
                        .filter(interp -> interp.getPosition() != null && interp.getPosition().equalsIgnoreCase(targetPosition))
                        .map(Interpretation::getMeaningOther)
                        .filter(Objects::nonNull)
                        .findFirst()
                        .orElse("День благоприятен для вдумчивых решений и внутреннего равновесия.");

                String aiPrediction = aiService.generateCardOfDayAdvice(card.getNameRu(), isDirect, dbMeaning);

                cardOfDayDto.setShortPrediction(aiPrediction);
                cardOfDayDto.setKeywords(isDirect ? "Прямое положение · Совет дня" : "Перевернутое положение · Предостережение дня");
                cardOfDayDto.setImageUrl("/images/cards/" + card.getId() + ".png");
            } else {
                throw new RuntimeException("Карты не найдены");
            }
        } catch (Exception e) {
            cardOfDayDto.setId(0L);
            cardOfDayDto.setCardName("Шут");
            cardOfDayDto.setArcanaType("STARCHIE");
            cardOfDayDto.setDirect(true);
            cardOfDayDto.setShortPrediction("Сегодня открывается пространство для свежих идей и смелых шагов. Доверьтесь интуиции и не бойтесь начать с чистого листа.");
            cardOfDayDto.setKeywords("Прямое положение · Совет дня");
            cardOfDayDto.setImageUrl("/images/cards/0.png");
        }

        // Запускаем фоновую генерацию гороскопов для всех 12 знаков через Ollama
        CompletableFuture.runAsync(aiService::generateDailyZodiacCache);

        Map<String, String> horoscopeMap = new HashMap<>();
        for (String sign : ZODIAC_SIGNS) {
            horoscopeMap.put(sign, aiService.getZodiacPrediction(sign));
        }

        dailyCache.put("cardOfDay", cardOfDayDto);
        dailyCache.put("horoscopes", horoscopeMap);
    }
}