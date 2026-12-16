package ru.habr.hibernate.example.parser;

import ru.habr.hibernate.example.parser.habr.HabrSettings;
import ru.habr.hibernate.example.parser.habr.HtmlLoader;

import java.nio.file.*;

public class SavePagesTool {
    public static void main(String[] args) throws Exception {
        HtmlLoader loader = new HtmlLoader(new HabrSettings(1, 3));
        Path dir = Path.of("src/test/resources/parser");
        Files.createDirectories(dir);
        for (int i = 1; i <= 3; i++) {
            Files.writeString(dir.resolve("habr-all-" + i + ".html"), loader.getSourceByPageId(i).outerHtml());
            Thread.sleep(2000);
        }
    }
}