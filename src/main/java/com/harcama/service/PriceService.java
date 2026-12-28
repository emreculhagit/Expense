package com.harcama.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Borsa İstanbul hisse fiyatlarını (yaklaşık 15 dk gecikmeli) resmi olmayan ücretsiz kaynaklardan alır.
 * Önce Yahoo Finance, olmazsa TradingView denenir. Sonuçlar 60 sn önbellekte tutulur.
 */
@Service
public class PriceService {

    private static final Logger log = LoggerFactory.getLogger(PriceService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Duration FRESH = Duration.ofSeconds(60);
    private static final Duration STALE_OK = Duration.ofMinutes(30);
    private static final Pattern SYMBOL = Pattern.compile("^[A-Z0-9]{2,8}$");
    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/124.0 Safari/537.36";

    public record Quote(BigDecimal price, Instant at) {
    }

    private final Map<String, Quote> cache = new ConcurrentHashMap<>();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /** Fiyatı alınabilen semboller için fiyat döner; alınamayanlar sonuçta yer almaz. */
    public Map<String, Quote> quotes(Collection<String> symbols) {
        Map<String, Quote> result = new HashMap<>();
        try (ExecutorService ex = Executors.newVirtualThreadPerTaskExecutor()) {
            Map<String, Future<Quote>> futures = new HashMap<>();
            for (String s : symbols) {
                futures.put(s, ex.submit(() -> quote(s)));
            }
            for (Map.Entry<String, Future<Quote>> e : futures.entrySet()) {
                try {
                    Quote q = e.getValue().get(12, TimeUnit.SECONDS);
                    if (q != null) {
                        result.put(e.getKey(), q);
                    }
                } catch (Exception ex2) {
                    log.warn("Fiyat alınamadı: {}", e.getKey());
                }
            }
        }
        return result;
    }

    Quote quote(String symbol) {
        if (!SYMBOL.matcher(symbol).matches()) {
            return null;
        }
        Quote cached = cache.get(symbol);
        Instant now = Instant.now();
        if (cached != null && Duration.between(cached.at(), now).compareTo(FRESH) < 0) {
            return cached;
        }

        BigDecimal price = fetchYahoo(symbol);
        if (price == null) {
            price = fetchTradingView(symbol);
        }
        if (price != null) {
            Quote q = new Quote(price, now);
            cache.put(symbol, q);
            return q;
        }
        // Kaynaklar yanıt vermezse son bilinen fiyatı 30 dakikaya kadar kullan
        if (cached != null && Duration.between(cached.at(), now).compareTo(STALE_OK) < 0) {
            return cached;
        }
        return null;
    }

    private BigDecimal fetchYahoo(String symbol) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(
                            "https://query1.finance.yahoo.com/v8/finance/chart/" + symbol + ".IS?interval=1d&range=1d"))
                    .timeout(Duration.ofSeconds(5))
                    .header("User-Agent", UA)
                    .header("Accept", "application/json")
                    .GET().build();
            HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) {
                log.warn("Yahoo {} için HTTP {}", symbol, r.statusCode());
                return null;
            }
            return parseYahoo(r.body());
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.warn("Yahoo hatası {}: {}", symbol, e.toString());
            return null;
        }
    }

    private BigDecimal fetchTradingView(String symbol) {
        try {
            String body = "{\"symbols\":{\"tickers\":[\"BIST:" + symbol + "\"]},\"columns\":[\"close\"]}";
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://scanner.tradingview.com/turkey/scan"))
                    .timeout(Duration.ofSeconds(5))
                    .header("User-Agent", UA)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) {
                log.warn("TradingView {} için HTTP {}", symbol, r.statusCode());
                return null;
            }
            return parseTradingView(r.body());
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.warn("TradingView hatası {}: {}", symbol, e.toString());
            return null;
        }
    }

    static BigDecimal parseYahoo(String json) {
        try {
            JsonNode n = MAPPER.readTree(json).path("chart").path("result").path(0).path("meta").path("regularMarketPrice");
            return n.isNumber() && n.asDouble() > 0 ? BigDecimal.valueOf(n.asDouble()) : null;
        } catch (Exception e) {
            return null;
        }
    }

    static BigDecimal parseTradingView(String json) {
        try {
            JsonNode n = MAPPER.readTree(json).path("data").path(0).path("d").path(0);
            return n.isNumber() && n.asDouble() > 0 ? BigDecimal.valueOf(n.asDouble()) : null;
        } catch (Exception e) {
            return null;
        }
    }
}
