package ru.habr.hibernate.example.parser.habr;

import org.jsoup.nodes.Document;

public interface Parser<T> {
    T Parse(Document document);
}
