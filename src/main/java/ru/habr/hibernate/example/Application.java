package ru.habr.hibernate.example;

//-Dparser=jsoup -Dsync.interval.seconds=300 -Dhabr.pages=3

import lombok.extern.slf4j.Slf4j;
import org.h2.tools.Server;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.parser.HabrParser;
import ru.habr.hibernate.example.parser.JsoupHabrParser;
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
    private static final String DEFAULT_HIBERNATE_CFG = "hibernate.cfg.xml";
    private static final String PROP_PARSER = "parser";
    private static final String PARSER_MOCK = "mock";
    private static final String PARSER_JSOUP = "jsoup";
    private static final String PROP_HABR_PAGES = "habr.pages";
    private static final int DEFAULT_HABR_PAGES = 1;
    private static final String PROP_SYNC_INTERVAL = "sync.interval.seconds";
    private static final int DEFAULT_SYNC_INTERVAL_SECONDS = 10;
    private static final String PROP_H2_CONSOLE = "h2.console";
    private static final String H2_CONSOLE_PORT = "8082";
    private static final int SHUTDOWN_TIMEOUT_SECONDS = 10;

    private static final int SYNC_INTERVAL_SECONDS =
        Integer.getInteger(PROP_SYNC_INTERVAL, DEFAULT_SYNC_INTERVAL_SECONDS);

    private SessionFactory sessionFactory;
    private SyncScheduler scheduler;
    private Server h2Console;

    public void start() {
        String parserType = System.getProperty(PROP_PARSER, PARSER_MOCK);
        boolean h2ConsoleEnabled = Boolean.parseBoolean(System.getProperty(PROP_H2_CONSOLE, "true"));

        if (h2ConsoleEnabled) {
            startH2Console();
        }

        sessionFactory = new Configuration().configure(DEFAULT_HIBERNATE_CFG).buildSessionFactory();

        HabrSyncService service = new HabrSyncService(
            sessionFactory,
            new AuthorRepository(sessionFactory),
            new CategoryRepository(sessionFactory),
            new PublicationRepository(sessionFactory),
            new PublicationMapper()
        );

        HabrParser parser = createParser(parserType);
        log.info("Используется парсер: {}", parser.getClass().getSimpleName());

        scheduler = new SyncScheduler(new SyncJob(parser, service), 0, SYNC_INTERVAL_SECONDS, TimeUnit.SECONDS);
        scheduler.start();
    }

    private HabrParser createParser(String type) {
        return switch (type) {
            case PARSER_JSOUP -> new JsoupHabrParser(1, Integer.getInteger(PROP_HABR_PAGES, DEFAULT_HABR_PAGES));
            default -> new MockHabrParser();
        };
    }

    private void startH2Console() {
        try {
            h2Console = Server.createWebServer("-web", "-webAllowOthers", "-webPort", H2_CONSOLE_PORT).start();
            log.info("H2 консоль доступна по адресу: {}", h2Console.getURL());
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void stop() {
        log.info("Остановка приложения, закрытие соединений...");
        if (scheduler != null) scheduler.stop(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        if (sessionFactory != null && !sessionFactory.isClosed()) sessionFactory.close();
        if (h2Console != null) h2Console.stop();
        log.info("Ресурсы успешно освобождены.");
    }
}
