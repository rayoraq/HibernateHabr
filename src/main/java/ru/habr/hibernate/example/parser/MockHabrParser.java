package ru.habr.hibernate.example.parser;

import lombok.extern.slf4j.Slf4j;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
public class MockHabrParser implements HabrParser {

    private static final LocalDateTime PUBLISHED_AT = LocalDateTime.of(2026, 1, 10, 12, 0);
    private static final int READING_TIME = 5;
    private static final String PREVIEW_TEMPLATE = "Краткое превью статьи %s";
    private static final String IMAGE_URL_TEMPLATE = "https://habr.com/img/%s.png";
    private static final String ARTICLE_URL_TEMPLATE = "https://habr.com/ru/articles/%s/";
    private static final ParsedPublicationDto.ParsedAuthorDto ALICE = new ParsedPublicationDto.ParsedAuthorDto(
        "alice",
        "Алиса",
        new BigDecimal("4.25"),
        100);
    private static final ParsedPublicationDto.ParsedAuthorDto BOB = new ParsedPublicationDto.ParsedAuthorDto(
        "bob",
        "Боб",
        new BigDecimal("3.75"),
        50);
    private static final ParsedPublicationDto.ParsedCategoryDto JAVA = new ParsedPublicationDto.ParsedCategoryDto(
        "java",
        "Java");
    private static final ParsedPublicationDto.ParsedCategoryDto TESTING = new ParsedPublicationDto.ParsedCategoryDto(
        "testing",
        "Тестирование");
    private static final ParsedPublicationDto.ParsedCategoryDto DB = new ParsedPublicationDto.ParsedCategoryDto(
        "db",
        "Базы данных");
    private static final int VIEWS_1 = 1000;
    private static final int VIEWS_2 = 500;
    private static final int VIEWS_3 = 300;

    @Override
    public List<ParsedPublicationDto> parseArticles() {
        log.info("Используется MockHabrParser: возвращаю 3 фиксированные статьи");
        return List.of(
            article("1", "Hibernate за 10 минут", VIEWS_1, ALICE, JAVA, DB),
            article("2", "Mockito без боли", VIEWS_2, ALICE, JAVA, TESTING),
            article("3", "H2 в тестах", VIEWS_3, BOB, TESTING, DB));
    }

    private ParsedPublicationDto article(
        String id,
        String title,
        int views,
        ParsedPublicationDto.ParsedAuthorDto author,
        ParsedPublicationDto.ParsedCategoryDto... cats
    ) {
        return new ParsedPublicationDto(
            title,
            PUBLISHED_AT,
            READING_TIME,
            views,
            PREVIEW_TEMPLATE.formatted(id),
            IMAGE_URL_TEMPLATE.formatted(id),
            ARTICLE_URL_TEMPLATE.formatted(id),
            author,
            List.of(cats));
    }
}

