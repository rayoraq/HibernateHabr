package ru.habr.hibernate.example;

import lombok.extern.slf4j.Slf4j;
import org.h2.tools.Server;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.parser.HabrParser;
import ru.habr.hibernate.example.parser.MockHabrParser;
import ru.habr.hibernate.example.repository.AuthorRepository;
import ru.habr.hibernate.example.repository.CategoryRepository;
import ru.habr.hibernate.example.repository.PublicationRepository;
import ru.habr.hibernate.example.service.HabrSyncService;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class Main {

    private static final int SYNC_INTERVAL_SECONDS = 10;

    public static void main(String[] args) {
        Server webServer;
        try {
            webServer = Server.createWebServer("-web", "-webAllowOthers", "-webPort", "8082").start();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        log.info("H2 консоль доступна по адресу: {}", webServer.getURL());

        SessionFactory sessionFactory = new Configuration().configure().buildSessionFactory();

        AuthorRepository authorRepository = new AuthorRepository(sessionFactory);
        CategoryRepository categoryRepository = new CategoryRepository(sessionFactory);
        PublicationRepository publicationRepository = new PublicationRepository(sessionFactory);
        PublicationMapper publicationMapper = new PublicationMapper();

        HabrSyncService syncService = new HabrSyncService(
            sessionFactory,
            authorRepository,
            categoryRepository,
            publicationRepository,
            publicationMapper
        );

        HabrParser habrParser = new MockHabrParser();
        log.info("Используется парсер: {}", habrParser.getClass().getSimpleName());

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

        Runnable syncTask = () -> {
            try {
                List<ParsedPublicationDto> parsedArticles = habrParser.parseArticles();
                if (!parsedArticles.isEmpty()) {
                    syncService.saveOrUpdateArticles(parsedArticles);
                    log.info("[{}] Синхронизировано статей: {}", LocalDateTime.now(), parsedArticles.size());
                } else {
                    log.info("[{}] Новых данных не получено.", LocalDateTime.now());
                }
            } catch (Exception e) {
                log.error("Ошибка во время выполнения задачи по расписанию: {}", e.getMessage(), e);
            }
        };

        scheduler.scheduleWithFixedDelay(syncTask, 0, SYNC_INTERVAL_SECONDS, TimeUnit.SECONDS);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Остановка приложения, закрытие соединений...");
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
            if (sessionFactory != null && !sessionFactory.isClosed()) {
                sessionFactory.close();
            }
            webServer.stop();
            log.info("Ресурсы успешно освобождены");
        }));
    }
}
