package ru.habr.hibernate.example.parser.habr;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

public final class HttpStatusUtil {

    private HttpStatusUtil() {}

    public static String describe(int status) {
        return switch (status) {
            case 400 -> "Bad Request — сервер не понял запрос";
            case 401 -> "Unauthorized — требуется авторизация";
            case 403 -> "Forbidden — доступ запрещён (возможно, anti-bot защита)";
            case 404 -> "Not Found — страница не существует";
            case 405 -> "Method Not Allowed — метод не поддерживается";
            case 408 -> "Request Timeout — сервер не дождался запроса";
            case 410 -> "Gone — страница удалена навсегда";
            case 429 -> "Too Many Requests — превышен лимит, снижайте интенсивность";
            case 500 -> "Internal Server Error — внутренняя ошибка сервера";
            case 502 -> "Bad Gateway — некорректный ответ вышестоящего сервера";
            case 503 -> "Service Unavailable — сервер временно недоступен";
            case 504 -> "Gateway Timeout — вышестоящий сервер не ответил вовремя";
            default -> status >= 500
                    ? "Server Error — ошибка на стороне сервера"
                    : status >= 400
                      ? "Client Error — ошибка в запросе"
                      : "Unknown HTTP status";
        };
    }

    public static boolean isTimeout(IOException e) {
        if (e instanceof HttpTimeoutException || e instanceof SocketTimeoutException) return true;
        String msg = e.getMessage();
        return msg != null && msg.toLowerCase().contains("timed out");
    }

    public static boolean isRetryable(int status) {
        return status >= 500 || status == 429 || status == 408;
    }
}