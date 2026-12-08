package com.fate.astrology.service;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class AiService {

    private final RestTemplate restTemplate = new RestTemplate();
    private static final String OLLAMA_URL = "http://localhost:11434/api/generate";
    private static final String MODEL_NAME = "qwen2.5:1.5b";
    private static final int MAX_LOGS = 200;
    private static final DateTimeFormatter LOG_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final char LF = (char) 10;
    private static final char CR = (char) 13;
    private static final char TAB = (char) 9;

    public record AiCallLog(
            long id,
            String timestamp,
            String source,
            String status,
            long durationMs,
            String promptPreview,
            String details
    ) {}

    private static final Map<String, String> ZODIAC_TOPICS = Map.ofEntries(
            Map.entry("ARIES", "Овен (смелость, энергия и удачный старт в делах)"),
            Map.entry("TAURUS", "Телец (финансовая стабильность, уют и приятная покупка)"),
            Map.entry("GEMINI", "Близнецы (хорошая новость, легкое общение и интересная встреча)"),
            Map.entry("CANCER", "Рак (душевное тепло, поддержка близких и спокойствие)"),
            Map.entry("LEO", "Лев (яркий успех, внимание окружающих и вдохновение)"),
            Map.entry("VIRGO", "Дева (ясность в делах, порядок и удачное решение задачи)"),
            Map.entry("LIBRA", "Весы (гармония в отношениях, баланс и верный выбор)"),
            Map.entry("SCORPIO", "Скорпион (сильная интуиция, уверенность и внутренний фокус)"),
            Map.entry("SAGITTARIUS", "Стрелец (оптимизм, удачные перемены и новые горизонты)"),
            Map.entry("CAPRICORN", "Козерог (успех в работе, продуктивность и твердый результат)"),
            Map.entry("AQUARIUS", "Водолей (свежая идея, свобода и приятный сюрприз)"),
            Map.entry("PISCES", "Рыбы (исполнение маленькой мечты, нежность и знаки судьбы)")
    );

    private static final Map<String, String> FALLBACK_PREDICTIONS = Map.ofEntries(
            Map.entry("ARIES", "Сегодня ваша энергия и решительность помогут легко сдвинуть с места важное дело."),
            Map.entry("TAURUS", "День принесет приятную стабильность, уют и хорошие новости в финансовых вопросах."),
            Map.entry("GEMINI", "Сегодня вас ждут легкое общение, интересные идеи и вдохновляющие новости."),
            Map.entry("CANCER", "День подарит душевное тепло, гармонию и приятную поддержку от близких людей."),
            Map.entry("LEO", "Сегодня отличный день, чтобы проявить себя, получить комплименты и поймать вдохновение."),
            Map.entry("VIRGO", "Сегодня вы легко наведете порядок в делах и найдете простое решение сложной задачи."),
            Map.entry("LIBRA", "День принесет внутреннюю гармонию, приятные встречи и удачный выбор в важном вопросе."),
            Map.entry("SCORPIO", "Сегодня ваша интуиция будет особенно острой и подскажет самый верный шаг."),
            Map.entry("SAGITTARIUS", "День откроет перед вами новые перспективы и подарит повод для искреннего оптимизма."),
            Map.entry("CAPRICORN", "Сегодня ваше упорство принесет заметный результат и уверенность в завтрашнем дне."),
            Map.entry("AQUARIUS", "День принесет свежие идеи, чувство свободы и неожиданный приятный сюрприз."),
            Map.entry("PISCES", "Сегодня звезды настроят вас на спокойную волну и помогут исполнить маленькую мечту.")
    );

    private final AtomicLong logIdSequence = new AtomicLong(1);
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong successfulRequests = new AtomicLong(0);
    private final AtomicLong failedRequests = new AtomicLong(0);
    private final AtomicLong totalLatencyMs = new AtomicLong(0);
    private final Deque<AiCallLog> callLogs = new ConcurrentLinkedDeque<>();

    private final Map<String, String> zodiacCache = new ConcurrentHashMap<>();
    private final AtomicBoolean isGeneratingZodiac = new AtomicBoolean(false);

    public double getSuccessRate() {
        long total = totalRequests.get();
        if (total == 0) return 100.0;
        long success = successfulRequests.get();
        if (success == 0) return 0.0;
        return Math.round((success * 1000.0) / total) / 10.0;
    }

    public Map<String, Object> getAiDiagnostics() {
        long total = totalRequests.get();
        long success = successfulRequests.get();
        long failed = failedRequests.get();
        long avgLatency = total > 0 ? Math.round((double) totalLatencyMs.get() / total) : 0;

        Map<String, Object> data = new HashMap<>();
        data.put("model", MODEL_NAME);
        data.put("endpoint", OLLAMA_URL);
        data.put("totalRequests", total);
        data.put("successfulRequests", success);
        data.put("failedRequests", failed);
        data.put("successRate", getSuccessRate());
        data.put("avgLatencyMs", avgLatency);
        data.put("zodiacCacheSize", zodiacCache.size());
        data.put("logs", new ArrayList<>(callLogs));
        return data;
    }

    public void resetStatsAndLogs() {
        totalRequests.set(0);
        successfulRequests.set(0);
        failedRequests.set(0);
        totalLatencyMs.set(0);
        callLogs.clear();
    }

    public Map<String, Object> pingAi() {
        long start = System.currentTimeMillis();
        String reply = askAiWithSource(
                "Ты диагностический модуль. Ответь одним словом на русском: ОК",
                "Проверка связи с сервером",
                15,
                "Тест соединения (Админ)"
        );
        long elapsed = System.currentTimeMillis() - start;

        Map<String, Object> res = new HashMap<>();
        res.put("online", reply != null && !reply.isBlank());
        res.put("latencyMs", elapsed);
        res.put("response", reply != null ? reply : "Нет ответа от Ollama");
        return res;
    }

    private void recordLog(String source, String status, long durationMs, String userPrompt, String details) {
        String preview = userPrompt == null ? "—" : collapseSpaces(userPrompt.replace(LF, ' ').replace(CR, ' ')).trim();
        if (preview.length() > 90) {
            preview = preview.substring(0, 90) + "...";
        }
        AiCallLog entry = new AiCallLog(
                logIdSequence.getAndIncrement(),
                LocalDateTime.now().format(LOG_TIME_FMT),
                source,
                status,
                durationMs,
                preview,
                details
        );
        callLogs.addFirst(entry);
        while (callLogs.size() > MAX_LOGS) {
            callLogs.pollLast();
        }
    }

    private String detectSource(String systemPrompt, String userPrompt) {
        String combined = ((systemPrompt != null ? systemPrompt : "") + " " + (userPrompt != null ? userPrompt : "")).toLowerCase();
        if (combined.contains("карта дня")) return "Карта дня";
        if (combined.contains("энциклопедическую статью")) return "Генерация лора карт";
        if (combined.contains("знака")) return "Гороскоп дня";
        if (combined.contains("вопрос пользователя")) return "Расклад Таро";
        return "Запрос к ИИ";
    }

    private String collapseSpaces(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        boolean prevSpace = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == ' ' || ch == TAB) {
                if (!prevSpace) {
                    sb.append(' ');
                    prevSpace = true;
                }
            } else {
                sb.append(ch);
                prevSpace = false;
            }
        }
        return sb.toString();
    }

    private boolean containsForeignScript(String text) {
        for (int i = 0; i < text.length(); i++) {
            Character.UnicodeScript script = Character.UnicodeScript.of(text.codePointAt(i));
            if (script == Character.UnicodeScript.HAN
                    || script == Character.UnicodeScript.HIRAGANA
                    || script == Character.UnicodeScript.KATAKANA
                    || script == Character.UnicodeScript.HANGUL
                    || script == Character.UnicodeScript.ARABIC) {
                return true;
            }
        }
        return false;
    }

    private String sanitizeRussianText(String raw) {
        if (raw == null) return null;
        String lfStr = String.valueOf(LF);
        String crStr = String.valueOf(CR);

        String cleaned = raw
                .replace("*", "")
                .replace("#", "")
                .replace("`", "")
                .replace("[", "")
                .replace("]", "")
                .replace(crStr + lfStr, lfStr)
                .replace(CR, LF);

        cleaned = collapseSpaces(cleaned);
        String tripleLf = lfStr + lfStr + lfStr;
        String doubleLf = lfStr + lfStr;
        while (cleaned.contains(tripleLf)) {
            cleaned = cleaned.replace(tripleLf, doubleLf);
        }
        cleaned = cleaned.trim();

        if (containsForeignScript(cleaned)) {
            return null;
        }
        return cleaned;
    }

    public String askAi(String systemPrompt, String userPrompt, int maxTokens) {
        return askAiWithSource(systemPrompt, userPrompt, maxTokens, detectSource(systemPrompt, userPrompt));
    }
    public String askAiWithSource(String systemPrompt, String userPrompt, int maxTokens, String source) {
        totalRequests.incrementAndGet();
        long startTime = System.currentTimeMillis();
        String doubleLf = String.valueOf(LF) + LF;
        String singleLf = String.valueOf(LF);
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", MODEL_NAME);
            requestBody.put("prompt", systemPrompt + doubleLf + "Инструкция: пиши строго на русском языке, без иероглифов и иностранных слов." + singleLf + "Задание: " + userPrompt);
            requestBody.put("stream", false);
            Map<String, Object> options = new HashMap<>();
            options.put("num_predict", maxTokens);
            options.put("temperature", 0.55);
            options.put("top_p", 0.85);
            options.put("repeat_penalty", 1.12);
            options.put("num_ctx", 2048);
            options.put("num_thread", Runtime.getRuntime().availableProcessors());
            options.put("f16_kv", true);
            requestBody.put("options", options);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    OLLAMA_URL,
                    HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<>() {}
            );
            long duration = System.currentTimeMillis() - startTime;
            totalLatencyMs.addAndGet(duration);
            Map<String, Object> body = response.getBody();
            if (body != null && body.containsKey("response")) {
                String rawResponse = (String) body.get("response");
                String cleanResponse = sanitizeRussianText(rawResponse);
                if (cleanResponse != null && !cleanResponse.isEmpty()) {
                    successfulRequests.incrementAndGet();
                    recordLog(source, "SUCCESS", duration, userPrompt, cleanResponse);
                    return cleanResponse;
                }
            }
            failedRequests.incrementAndGet();
            recordLog(source, "ERROR", duration, userPrompt, "Некорректный или пустой ответ модели (отфильтрован)");
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            totalLatencyMs.addAndGet(duration);
            failedRequests.incrementAndGet();
            String errorMsg = e.getClass().getSimpleName() + ": " + e.getMessage();
            System.err.println("Локальный ИИ не отвечает: " + errorMsg);
            recordLog(source, "ERROR", duration, userPrompt, errorMsg);
        }
        return null;
    }
    public String generateCardOfDayAdvice(String cardName, boolean isDirect, String baseMeaning) {
        String pos = isDirect ? "прямом положении" : "перевернутом положении";
        String systemPrompt = "Ты — опытный таролог. Пиши строго на грамотном русском языке, прозой (НЕ стихами). " +
                "Дай краткое напутствие на сегодняшний день исходя из выпавшей карте Таро в 2-3 связных предложениях. " +
                "Обращайся на «вы». Не используй кавычки, списки и заголовки.";
        String userPrompt = "Карта дня: " + cardName + " (" + pos + "). Базовый смысл: " + baseMeaning;
        String aiText = askAiWithSource(systemPrompt, userPrompt, 160, "Карта дня (" + cardName + ")");
        if (aiText != null && aiText.length() > 20) {
            return aiText;
        }
        return baseMeaning;
    }
    public String getZodiacPrediction(String signEn) {
        String normalizedSign = signEn.toUpperCase();
        String key = normalizedSign + "_" + LocalDate.now();
        return zodiacCache.getOrDefault(key,
                FALLBACK_PREDICTIONS.getOrDefault(normalizedSign, "Сегодня вас ждет светлый и удачный день."));
    }
    public void generateDailyZodiacCache() {
        if (!isGeneratingZodiac.compareAndSet(false, true)) {
            return;
        }
        try {
            LocalDate today = LocalDate.now();
            for (Map.Entry<String, String> entry : ZODIAC_TOPICS.entrySet()) {
                String key = entry.getKey() + "_" + today;
                if (zodiacCache.containsKey(key)) continue;
                String systemPrompt = "Ты — добрый астролог. Пиши ТОЛЬКО на русском языке кириллицей. " +
                        "Напиши теплое пожелание на день для знака зодиака в ОДНОМ законченном предложении (10-15 слов). " +
                        "Запрещено использовать иероглифы, английские слова, списки и кавычки.";
                String userPrompt = "Знак зодиака: " + entry.getValue() + ".";
                String raw = askAiWithSource(systemPrompt, userPrompt, 55, "Гороскоп дня (" + entry.getKey() + ")");
                if (raw != null && !raw.isBlank()) {
                    String cleaned = collapseSpaces(raw.replace('"', ' ').replace(LF, ' ').replace(CR, ' ')).trim();
                    int dotIdx = cleaned.indexOf('.');
                    int exclIdx = cleaned.indexOf('!');
                    int endIdx = -1;
                    if (dotIdx > 0 && exclIdx > 0) endIdx = Math.min(dotIdx, exclIdx);
                    else if (dotIdx > 0) endIdx = dotIdx;
                    else if (exclIdx > 0) endIdx = exclIdx;
                    String firstSentence = endIdx > 0 ? cleaned.substring(0, endIdx + 1).trim() : cleaned;
                    if (!firstSentence.isEmpty()) {
                        zodiacCache.put(key, firstSentence);
                    }
                }
                Thread.sleep(400);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            isGeneratingZodiac.set(false);
        }
    }
}