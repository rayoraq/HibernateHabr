package ru.habr.hibernate.example.parser.habr;

import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.dto.ParsedPublicationDto.ParsedAuthorDto;
import ru.habr.hibernate.example.dto.ParsedPublicationDto.ParsedCategoryDto;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HabrArticleMapper {
    private static final Pattern DIGITS = Pattern.compile("(\\d+)");

    private HabrArticleMapper() {}

    public static Optional<ParsedPublicationDto> toDto(HabrArticle a) {
        if (isBlank(a.getTitle()) || isBlank(a.getUsername()) || isBlank(a.getFullTextUrl())) {
            return Optional.empty();
        }
        String nickname = a.getUsername().trim();
        ParsedAuthorDto author = new ParsedAuthorDto(limit(nickname, 64), limit(nickname, 128), null, null);

        Map<String, ParsedCategoryDto> categories = new LinkedHashMap<>();
        if (a.getHubs() != null) {
            for (HabrArticle.Hub h : a.getHubs()) {
                categories.putIfAbsent(h.slug(),
                    new ParsedCategoryDto(limit(h.slug(), 128), limit(h.title(), 128)));
            }
        }

        String preview = (a.getPreviewText() == null || a.getPreviewText().isEmpty())
            ? null : String.join("\n\n", a.getPreviewText());

        return Optional.of(new ParsedPublicationDto(
            limit(a.getTitle().trim(), 255),
            a.getDatetimePublished(),
            parseMinutes(a.getReadingTime()),
            a.getViewCount(),
            preview,
            a.getImages() != null && a.getImages().length() <= 512 ? a.getImages() : null,
            a.getFullTextUrl(),
            author,
            new ArrayList<>(categories.values())));
    }

    static Integer parseMinutes(String raw) {
        if (raw == null) return null;
        Matcher m = DIGITS.matcher(raw);
        return m.find() ? Integer.valueOf(m.group(1)) : null;
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
    private static String limit(String s, int max) { return s.length() <= max ? s : s.substring(0, max); }
}
