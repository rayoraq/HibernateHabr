package ru.habr.hibernate.example.parser;

import lombok.extern.slf4j.Slf4j;
import org.jsoup.nodes.Document;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.parser.habr.HabrArticle;
import ru.habr.hibernate.example.parser.habr.HabrArticleMapper;
import ru.habr.hibernate.example.parser.habr.HabrPageParser;
import ru.habr.hibernate.example.parser.habr.HabrSettings;
import ru.habr.hibernate.example.parser.habr.HtmlLoader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
public class JsoupHabrParser implements HabrParser {
    @FunctionalInterface
    public interface PageSource {
        Document load(int page) throws IOException;
    }

    private final PageSource source;
    private final int startPage;
    private final int endPage;
    private final long pauseMs;
    private final HabrPageParser pageParser = new HabrPageParser();

    public JsoupHabrParser(int startPage, int endPage) {
        this(loaderFor(startPage, endPage), startPage, endPage, 1000);
    }

    public JsoupHabrParser(PageSource source, int startPage, int endPage, long pauseMs) {
        this.source = source;
        this.startPage = startPage;
        this.endPage = endPage;
        this.pauseMs = pauseMs;
    }

    private static PageSource loaderFor(int start, int end) {
        HtmlLoader loader = new HtmlLoader(new HabrSettings(start, end));
        return loader::getSourceByPageId;
    }

    @Override
    public List<ParsedPublicationDto> parseArticles() {
        log.info("Используется парсер: JsoupHabrParser (страницы {}-{})", startPage, endPage);
        Map<String, ParsedPublicationDto> byUrl = new LinkedHashMap<>();
        int failedPages = 0;

        for (int page = startPage; page <= endPage; page++) {
            try {
                Document doc = source.load(page);
                for (HabrArticle article : pageParser.Parse(doc)) {
                    Optional<ParsedPublicationDto> dto = HabrArticleMapper.toDto(article);
                    if (dto.isPresent()) byUrl.putIfAbsent(dto.get().fullTextUrl(), dto.get());
                    else log.warn("Статья id={} пропущена: нет заголовка, автора или адреса", article.getId());
                }
            } catch (IOException e) {
                failedPages++;
                log.warn("Страница {} не загружена: {}", page, e.getMessage());
            }
            if (page < endPage && pauseMs > 0) {
                try {
                    Thread.sleep(pauseMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        if (failedPages == endPage - startPage + 1) {
            throw new UncheckedIOException(new IOException("Ни одна страница Habr не загружена"));
        }
        return new ArrayList<>(byUrl.values());
    }
}
