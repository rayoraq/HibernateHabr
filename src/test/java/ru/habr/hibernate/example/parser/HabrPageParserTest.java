package ru.habr.hibernate.example.parser;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.parser.habr.HabrArticle;
import ru.habr.hibernate.example.parser.habr.HabrArticleMapper;
import ru.habr.hibernate.example.parser.habr.HabrPageParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.SoftAssertions.assertSoftly;

class HabrPageParserTest {

    private static final String BASE_URI = "https://habr.com";
    private static final String RESOURCES_DIR = "/parser/";
    private static final String SAMPLE_FILE = "habr-sample.html";

    private static final int EXPECTED_SAMPLE_ARTICLES = 3;
    private static final int EXPECTED_VALID_DTOS = 2;
    private static final int EXPECTED_HUBS_COUNT = 2;
    private static final int MAX_TITLE_LENGTH = 255;
    private static final String FIRST_URL = BASE_URI + "/ru/articles/900001/";
    private static final String FIRST_AVATAR = BASE_URI + "/avatar/ivan.png";
    private static final String FIRST_IMAGE = BASE_URI + "/img/900001.png";

    private static final String FIRST_TITLE = "Hibernate за 10 минут";
    private static final String FIRST_AUTHOR = "ivan";
    private static final LocalDateTime FIRST_PUBLISHED_AT = LocalDateTime.of(2026, 1, 10, 12, 0);
    private static final String FIRST_READING_TIME_RAW = "7 мин";
    private static final int FIRST_READING_TIME_MINUTES = 7;
    private static final int FIRST_VIEWS = 12345;
    private static final List<String> FIRST_PREVIEW_PARAGRAPHS = List.of("Первый абзац.", "Второй абзац.");
    private static final String FIRST_PREVIEW_JOINED = "Первый абзац.\n\nВторой абзац.";
    private static final HabrArticle.Hub JAVA_HUB = new HabrArticle.Hub("java", "Java");

    private static final String SECOND_TITLE = "Mockito без боли";

    private HabrPageParser parser;

    @BeforeEach
    void setUp() {
        parser = new HabrPageParser();
    }

    static Document loadHtml(String fileName) throws IOException {
        try (InputStream in = HabrPageParserTest.class.getResourceAsStream(RESOURCES_DIR + fileName)) {
            assertThat(in)
                .as("Файл %s должен существовать в src/test/resources/parser", fileName)
                .isNotNull();
            return Jsoup.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), BASE_URI);
        }
    }

    @Test
    void givenSampleHtml_whenParse_thenExtractsAllFieldsOfFirstArticle() throws IOException {
        Document doc = loadHtml(SAMPLE_FILE);

        List<HabrArticle> result = parser.Parse(doc);

        assertThat(result).hasSize(EXPECTED_SAMPLE_ARTICLES);
        HabrArticle first = result.get(0);

        assertSoftly(softly -> {
            softly.assertThat(first.getTitle()).isEqualTo(FIRST_TITLE);
            softly.assertThat(first.getFullTextUrl()).isEqualTo(FIRST_URL);
            softly.assertThat(first.getUsername()).isEqualTo(FIRST_AUTHOR);
            softly.assertThat(first.getDatetimePublished()).isEqualTo(FIRST_PUBLISHED_AT);
            softly.assertThat(first.getReadingTime()).isEqualTo(FIRST_READING_TIME_RAW);
            softly.assertThat(first.getViewCount()).isEqualTo(FIRST_VIEWS);
            softly.assertThat(first.getUserpic()).isEqualTo(FIRST_AVATAR);
            softly.assertThat(first.getImages()).isEqualTo(FIRST_IMAGE);
            softly.assertThat(first.getPreviewText()).isEqualTo(FIRST_PREVIEW_PARAGRAPHS);
            softly.assertThat(first.getHubs()).hasSize(EXPECTED_HUBS_COUNT);
            softly.assertThat(first.getHubs().get(0)).isEqualTo(JAVA_HUB);
        });
    }

    @Test
    void givenCardWithoutOptionalFields_whenParse_thenSetsNullsWithoutErrors() throws IOException {
        Document doc = loadHtml(SAMPLE_FILE);

        HabrArticle second = parser.Parse(doc).get(1);

        assertSoftly(softly -> {
            softly.assertThat(second.getTitle()).isEqualTo(SECOND_TITLE);
            softly.assertThat(second.getImages()).isNull();
            softly.assertThat(second.getDatetimePublished()).isNull();
            softly.assertThat(second.getHubs()).isEmpty();
        });
    }

    @Test
    void givenSampleArticles_whenMappedToDto_thenDropsInvalidCardAndConvertsFields() throws IOException {
        Document doc = loadHtml(SAMPLE_FILE);

        List<ParsedPublicationDto> dtos = parser.Parse(doc).stream()
            .map(HabrArticleMapper::toDto)
            .flatMap(Optional::stream)
            .toList();

        assertThat(dtos).hasSize(EXPECTED_VALID_DTOS);
        ParsedPublicationDto first = dtos.get(0);

        assertSoftly(softly -> {
            softly.assertThat(first.readingTime()).isEqualTo(FIRST_READING_TIME_MINUTES);
            softly.assertThat(first.previewText()).isEqualTo(FIRST_PREVIEW_JOINED);
            softly.assertThat(first.author().nickname()).isEqualTo(FIRST_AUTHOR);
            softly.assertThat(first.categories().get(0).slug()).isEqualTo(JAVA_HUB.slug());
        });
    }

    @Test
    void givenEmptyHtml_whenParse_thenReturnsEmptyList() {
        Document emptyDoc = Jsoup.parse("<html></html>");

        List<HabrArticle> result = parser.Parse(emptyDoc);

        assertThat(result).isEmpty();
    }

    @ParameterizedTest(name = "Сохраненная страница: {0}")
    @ValueSource(strings = {"habr-all-1.html", "habr-all-2.html", "habr-all-3.html"})
    void givenRealSavedHabrPage_whenParseAndMap_thenProducesValidDtos(String fileName) throws IOException {
        Document doc = loadHtml(fileName);

        List<ParsedPublicationDto> dtos = parser.Parse(doc).stream()
            .map(HabrArticleMapper::toDto)
            .flatMap(Optional::stream)
            .toList();

        assertThat(dtos)
            .as("Ни одной статьи не распарсилось — проверьте селекторы в HabrSelectors")
            .isNotEmpty();

        assertThat(dtos).allSatisfy(dto -> assertSoftly(softly -> {
            softly.assertThat(dto.title().length()).isLessThanOrEqualTo(MAX_TITLE_LENGTH);
            softly.assertThat(dto.fullTextUrl()).startsWith(BASE_URI + "/");
            softly.assertThat(dto.author().nickname()).isNotBlank();
        }));

        assertThat(dtos)
            .as("Хотя бы у одной статьи на странице должны быть хабы")
            .anyMatch(dto -> !dto.categories().isEmpty());
    }
}
