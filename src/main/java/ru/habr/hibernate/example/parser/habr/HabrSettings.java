package ru.habr.hibernate.example.parser.habr;

public class HabrSettings extends ParserSettings {

    public HabrSettings(int start, int end) {
        this.startPoint = start;
        this.endPoint = end;

        this.baseUrl = "https://habr.com/ru/all";
        this.prefix = "page{CurrentId}";
    }
}
