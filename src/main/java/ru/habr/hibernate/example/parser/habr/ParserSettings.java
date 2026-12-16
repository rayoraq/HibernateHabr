/*
package org.example;

public abstract class ParserSettings {

    // Адрес сайта
    public static String BASE_URL;

    // префикс страницы
    public static String PREFIX;

    // начало пагинации
    protected int startPoint;

    // конец пагинации
    protected int endPoint;

    public int getStartPoint(){
        return startPoint;
    }
    public int getEndPoint(){
        return endPoint;
    }
}*/
package ru.habr.hibernate.example.parser.habr;

public abstract class ParserSettings {

    protected String baseUrl;
    protected String prefix;
    protected int startPoint;
    protected int endPoint;


    public String getBaseUrl() {
        return baseUrl;
    }

    public String getPrefix() {
        return prefix;
    }

    public int getStartPoint() {
        return startPoint;
    }

    public int getEndPoint() {
        return endPoint;
    }
}
