package ru.habr.hibernate.example;

public class Main {
    public static void main(String[] args) {
        Application app = new Application();
        app.start();
        Runtime.getRuntime().addShutdownHook(new Thread(app::stop));
    }
}