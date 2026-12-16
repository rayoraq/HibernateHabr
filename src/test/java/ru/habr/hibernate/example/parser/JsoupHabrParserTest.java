package ru.habr.hibernate.example.parser;

import org.junit.jupiter.api.Test;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsoupHabrParserTest {

    private static final String SAMPLE_FILE = "habr-sample.html";
    private static final int START_PAGE = 1;
    private static final int BROKEN_PAGE = 2;
    private static final int END_PAGE = 3;
    private static final long NO_PAUSE_MS = 0L;
    private static final int EXPECTED_UNIQUE_ARTICLES = 2;

    @Test
    void givenOnePageFailsAndDuplicatesExist_whenParseArticles_thenSkipsFailedAndDeduplicates() {
        JsoupHabrParser parser = new JsoupHabrParser(
            page -> {
                if (page == BROKEN_PAGE) {
                    throw new IOException("Connection reset");
                }
                return HabrPageParserTest.loadHtml(SAMPLE_FILE);
            }, START_PAGE, END_PAGE, NO_PAUSE_MS);

        List<ParsedPublicationDto> result = parser.parseArticles();

        assertThat(result)
            .as("Должны остаться 2 уникальные статьи со страниц 1 и 3 без дубликатов")
            .hasSize(EXPECTED_UNIQUE_ARTICLES);
    }

    @Test
    void givenAllPagesFail_whenParseArticles_thenThrowsUncheckedIOException() {
        JsoupHabrParser parser = new JsoupHabrParser(
            page -> {
                throw new IOException("Habr unavailable");
            }, START_PAGE, BROKEN_PAGE, NO_PAUSE_MS);

        assertThatThrownBy(parser::parseArticles)
            .isInstanceOf(UncheckedIOException.class);
    }
}
