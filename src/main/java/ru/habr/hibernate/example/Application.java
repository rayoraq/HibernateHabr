package ru.habr.hibernate.example;

import lombok.extern.slf4j.Slf4j;
import org.h2.tools.Server;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.parser.HabrParser;
import ru.habr.hibernate.example.parser.MockHabrParser;
import ru.habr.hibernate.example.repository.AuthorRepository;
import ru.habr.hibernate.example.repository.CategoryRepository;
import ru.habr.hibernate.example.repository.PublicationRepository;
import ru.habr.hibernate.example.scheduler.SyncJob;
import ru.habr.hibernate.example.scheduler.SyncScheduler;
import ru.habr.hibernate.example.service.HabrSyncService;

import java.sql.SQLException;
import java.util.concurrent.TimeUnit;

@Slf4j
public class Application {
    private static final int SYNC_INTERVAL_SECONDS = 10;

    private SessionFactory sessionFactory;
    private SyncScheduler scheduler;
    private Server h2Console;

    public void start() {
        String cfg = System.getProperty("hibernate.cfg", "hibernate.cfg.xml");
        String parserType = System.getProperty("parser", "mock");
        boolean h2ConsoleEnabled = Boolean.parseBoolean(System.getProperty("h2.console", "true"));

        if (h2ConsoleEnabled) {
            startH2Console();
        }

        sessionFactory = new Configuration().configure(cfg).buildSessionFactory();

        HabrSyncService service = new HabrSyncService(
            sessionFactory,
            new AuthorRepository(sessionFactory),
            new CategoryRepository(sessionFactory),
            new PublicationRepository(sessionFactory),
            new PublicationMapper());

        HabrParser parser = createParser(parserType);
        log.info("Используется парсер: {}", parser.getClass().getSimpleName());

        scheduler = new SyncScheduler(new SyncJob(parser, service), 0, SYNC_INTERVAL_SECONDS, TimeUnit.SECONDS);
        scheduler.start();
    }

    private HabrParser createParser(String type) {
        return new MockHabrParser();
    }

    private void startH2Console() {
        try {
            h2Console = Server.createWebServer("-web", "-webAllowOthers", "-webPort", "8082").start();
            log.info("H2 консоль доступна по адресу: {}", h2Console.getURL());
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void stop() {
        log.info("Остановка приложения, закрытие соединений...");
        if (scheduler != null) scheduler.stop(10, TimeUnit.SECONDS);
        if (sessionFactory != null && !sessionFactory.isClosed()) sessionFactory.close();
        if (h2Console != null) h2Console.stop();
        log.info("Ресурсы успешно освобождены.");
    }
}
