package ru.habr.hibernate.example.parser.habr;

import org.jsoup.Connection;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class HtmlLoader {
    private static final Logger log = LoggerFactory.getLogger(HtmlLoader.class);
    private static final int DEFAULT_TIMEOUT_MS = 20_000;

    private final String baseUrl;
    private final String prefix;
    private final int timeoutMs;

    public HtmlLoader(ParserSettings settings) { this(settings, DEFAULT_TIMEOUT_MS); }

    public HtmlLoader(ParserSettings settings, int timeoutMs) {
        this.baseUrl = settings.getBaseUrl();
        this.prefix = settings.getPrefix();
        this.timeoutMs = timeoutMs;
    }

    public Document getSourceByPageId(int id) throws IOException {
        String currentUrl = (baseUrl + "/" + prefix).replace("{CurrentId}", Integer.toString(id));
        log.debug("GET {}", currentUrl);
        try {
            Connection connection = Jsoup.connect(currentUrl)
                .header("accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8")
                .header("accept-language", "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7")
                .header("cache-control", "max-age=0")
                .header("sec-fetch-dest", "document")
                .header("sec-fetch-mode", "navigate")
                .header("sec-fetch-site", "none")
                .header("sec-fetch-user", "?1")
                .header("upgrade-insecure-requests", "1")
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/154.0.0.0 Safari/537.36")
                .timeout(timeoutMs);
            Document doc = connection.get();
            log.debug("Загружено {} символов с {}", doc.outerHtml().length(), currentUrl);
            return doc;
        } catch (HttpStatusException e) {
            int status = e.getStatusCode();
            log.error("HTTP {} — {} | {}", status, HttpStatusUtil.describe(status), currentUrl);
            throw e;
        } catch (IOException e) {
            if (HttpStatusUtil.isTimeout(e)) log.warn("Таймаут {} мс | {}", timeoutMs, currentUrl);
            else log.warn("Сетевой сбой: {} — {} | {}", e.getClass().getSimpleName(), e.getMessage(), currentUrl);
            throw e;
        }
    }
}
