package ru.habr.hibernate.example.parser.habr;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class HabrArticle {

    public record Hub(String slug, String title) {
    }

    String id;
    String title;
    String userpic;
    String username;
    LocalDateTime datetimePublished;
    String readingTime;
    int viewCount;
    String images;
    List<Hub> hubs;
    List<String> previewText;
    String difficulty;
    List<String> variantCases;
    String fullTextUrl;
}
