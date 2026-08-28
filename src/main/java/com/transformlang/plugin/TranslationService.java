package com.transformlang.plugin;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.transformlang.plugin.util.RateLimiter;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Goi API dich thuat mien phi MyMemory (khong can API key).
 * https://mymemory.translated.net/doc/spec.php
 *
 * De tranh lag server khi co nhieu noi dung can dich cung luc (vd: mo GUI
 * lon nhieu item, scoreboard cap nhat lien tuc...), dich vu nay:
 *  - Dung mot thread pool CO GIOI HAN (khong phai unbounded) cho cac request HTTP.
 *  - Ap dung RateLimiter: toi da N request/giay, vuot qua se bi bo qua ngay
 *    (khong xep hang), va se duoc thu lai o lan sau nho co cache.
 */
public class TranslationService {

    private final TransformLanguage plugin;
    private final HttpClient httpClient;
    private final ExecutorService asyncExecutor;
    private final RateLimiter rateLimiter;
    private final int timeoutSeconds;
    private final String endpoint;
    private final String contactEmail;

    public TranslationService(TransformLanguage plugin, FileConfiguration config) {
        this.plugin = plugin;
        this.endpoint = config.getString("api.endpoint", "https://api.mymemory.translated.net/get");
        this.contactEmail = config.getString("api.email", "");
        this.timeoutSeconds = config.getInt("api.timeout-seconds", 5);

        int maxConcurrent = Math.max(1, config.getInt("translation-rate-limit.max-concurrent-http", 4));
        int maxPerSecond = Math.max(1, config.getInt("translation-rate-limit.max-requests-per-second", 8));

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();

        // Thread pool CO GIOI HAN: chi toi da "maxConcurrent" luong xu ly HTTP
        // cung luc, thay vi tao luong khong gioi han (nguyen nhan chinh gay lag
        // khi co qua nhieu yeu cau dich cung mot luc, vd: mo GUI 50 item).
        this.asyncExecutor = Executors.newFixedThreadPool(maxConcurrent, r -> {
            Thread t = new Thread(r, "TransformLanguage-Translator");
            t.setDaemon(true);
            return t;
        });

        this.rateLimiter = new RateLimiter(maxPerSecond);
        // Nap lai token moi giay bang Bukkit scheduler (chay bat dong bo, khong dung main thread).
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, rateLimiter::refill, 20L, 20L);
    }

    /**
     * Dich van ban bat dong bo. sourceLang co the la "auto".
     * Neu da vuot gioi han rate limit trong giay hien tai, tra ve null NGAY
     * (khong goi API, khong lam nghen thread pool) - noi goi nen tu xu ly
     * truong hop null bang cach giu nguyen text goc va thu lai sau.
     */
    public CompletableFuture<String> translateAsync(String text, String sourceLang, String targetLang) {
        if (!rateLimiter.tryAcquire()) {
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.supplyAsync(() -> translateBlocking(text, sourceLang, targetLang), asyncExecutor);
    }

    /**
     * Dich van ban dong bo (blocking). Chi goi ham nay tu luong da la async
     * (vi du: ben trong AsyncChatEvent hoac cac tac vu nen), KHONG goi tu
     * main server thread.
     */
    public String translateBlocking(String text, String sourceLang, String targetLang) {
        try {
            String langPair = URLEncoder.encode(sourceLang, StandardCharsets.UTF_8)
                    + "|" + URLEncoder.encode(targetLang, StandardCharsets.UTF_8);
            StringBuilder url = new StringBuilder(endpoint)
                    .append("?q=").append(URLEncoder.encode(text, StandardCharsets.UTF_8))
                    .append("&langpair=").append(langPair);

            if (contactEmail != null && !contactEmail.isBlank()) {
                url.append("&de=").append(URLEncoder.encode(contactEmail, StandardCharsets.UTF_8));
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url.toString()))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                plugin.getLogger().warning("Translation API tra ve ma loi: " + response.statusCode());
                return null;
            }

            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            JsonObject responseData = json.getAsJsonObject("responseData");
            if (responseData == null || !responseData.has("translatedText")) {
                return null;
            }
            return responseData.get("translatedText").getAsString();
        } catch (Exception e) {
            plugin.getLogger().warning("Loi khi dich van ban: " + e.getMessage());
            return null;
        }
    }

    public void shutdown() {
        asyncExecutor.shutdownNow();
    }
}
