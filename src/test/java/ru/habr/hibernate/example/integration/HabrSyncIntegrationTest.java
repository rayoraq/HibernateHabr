package ru.habr.hibernate.example.integration;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Info;
import ru.habr.hibernate.example.entity.Publication;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.AuthorRepository;
import ru.habr.hibernate.example.repository.CategoryRepository;
import ru.habr.hibernate.example.repository.PublicationRepository;
import ru.habr.hibernate.example.service.HabrSyncService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.SoftAssertions.assertSoftly;

class HabrSyncIntegrationTest {
    private static final String URL_1 = "https://habr.com/ru/articles/1/";
    private static final String URL_2 = "https://habr.com/ru/articles/2/";
    private static final LocalDateTime PUBLISHED_AT = LocalDateTime.of(2026, 12, 10, 10, 30);
    private static final int READING_TIME = 7;
    private static final String PREVIEW_TEXT = "Превью";
    private static final String IMAGE_URL = "https://habr.com/img.png";
    private static final String AUTHOR_NICKNAME = "anna";
    private static final String AUTHOR_NAME = "Анна";
    private static final String AUTHOR_RATING = "4.50";
    private static final String AUTHOR_RATING_UPDATED = "4.80";
    private static final int AUTHOR_FOLLOWERS = 10;
    private static final int AUTHOR_FOLLOWERS_UPDATED = 250;
    private static final String CAT_JAVA = "java";
    private static final String CAT_TESTING = "testing";
    private static final String CAT_HIBERNATE = "hibernate";
    private static final long EXPECTED_TWO = 2L;
    private static final long EXPECTED_ONE = 1L;
    private static final long EXPECTED_THREE = 3L;
    private static final long EXPECTED_FOUR = 4L;
    private static final long EXPECTED_ZERO = 0L;
    private static final String TITLE_1 = "Статья 1";
    private static final String TITLE_2 = "Статья 2";
    private static final String TITLE_OLD = "Старый заголовок";
    private static final String TITLE_NEW = "Новый заголовок";
    private static final String TITLE_GOOD = "Нормальная";
    private static final String TITLE_BROKEN = null;
    private static final int VIEWS_100 = 100;
    private static final int VIEWS_200 = 200;
    private static final int VIEWS_5000 = 5000;
    private static final int VIEWS_1 = 1;
    private static final int VIEWS_2 = 2;

    private SessionFactory sessionFactory;
    private AuthorRepository authorRepository;
    private CategoryRepository categoryRepository;
    private PublicationRepository publicationRepository;
    private HabrSyncService syncService;

    @BeforeEach
    void setUp() {
        sessionFactory = new Configuration().configure().buildSessionFactory();
        authorRepository = new AuthorRepository(sessionFactory);
        categoryRepository = new CategoryRepository(sessionFactory);
        publicationRepository = new PublicationRepository(sessionFactory);
        syncService = new HabrSyncService(
            sessionFactory,
            authorRepository,
            categoryRepository,
            publicationRepository,
            new PublicationMapper()
        );
    }

    @AfterEach
    void tearDown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }

    private <T> T inTransaction(Function<Session, T> work) {
        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            T result = work.apply(session);
            tx.commit();
            return result;
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        }
    }

    private void runInTransaction(Consumer<Session> work) {
        inTransaction(s -> {
            work.accept(s);
            return null;
        });
    }

    private long count(Class<?> entity) {
        return inTransaction(s -> s.createQuery(
                "select count(e) from " +
                    entity.getSimpleName() + " e",
                Long.class)
            .getSingleResult());
    }

    private long joinTableRows() {
        return inTransaction(s -> s.createNativeQuery(
                    "select count(*) from publication_categories", Long.class
                )
                .getSingleResult()
        );
    }

    private ParsedPublicationDto dto(
        String url,
        String title,
        int views,
        String authorName,
        int followers,
        String rating,
        String... categorySlugs
    ) {
        List<ParsedPublicationDto.ParsedCategoryDto> cats = Arrays.stream(categorySlugs)
            .map(slug -> new ParsedPublicationDto.ParsedCategoryDto(slug, "Рубрика " + slug)).toList();

        return new ParsedPublicationDto(
            title,
            PUBLISHED_AT,
            READING_TIME,
            views,
            PREVIEW_TEXT,
            IMAGE_URL,
            url,
            new ParsedPublicationDto.ParsedAuthorDto(
                AUTHOR_NICKNAME,
                authorName,
                new BigDecimal(rating),
                followers
            ),
            cats);
    }


    @Test
    void givenTwoArticlesWithSharedAuthor_whenFirstSync_thenInsertsWithoutDuplicates() {
        ParsedPublicationDto a = dto(
            URL_1,
            TITLE_1,
            VIEWS_100,
            AUTHOR_NAME,
            AUTHOR_FOLLOWERS,
            AUTHOR_RATING,
            CAT_JAVA,
            CAT_TESTING);
        ParsedPublicationDto b = dto(
            URL_2,
            TITLE_2,
            VIEWS_200,
            AUTHOR_NAME,
            AUTHOR_FOLLOWERS,
            AUTHOR_RATING,
            CAT_JAVA,
            CAT_HIBERNATE);

        syncService.saveOrUpdateArticles(List.of(a, b));

        assertSoftly(softly -> {
            softly.assertThat(count(Publication.class)).isEqualTo(EXPECTED_TWO);
            softly.assertThat(count(Info.class))
                .as("у каждой статьи свой Info (1:1)")
                .isEqualTo(EXPECTED_TWO);
            softly.assertThat(count(Author.class))
                .as("автор общий, дубликата нет")
                .isEqualTo(EXPECTED_ONE);
            softly.assertThat(count(Category.class))
                .as("java не дублируется")
                .isEqualTo(EXPECTED_THREE);
            softly.assertThat(joinTableRows())
                .as("2 статьи * 2 рубрики = 4 строки связующей таблицы")
                .isEqualTo(EXPECTED_FOUR);
        });
    }

    @Test
    void givenExistingArticle_whenRepeatedSync_thenUpdatesFieldsAndKeepsPrimaryKeys() {
        syncService.saveOrUpdateArticles(List.of(dto(
            URL_1,
            TITLE_OLD,
            VIEWS_100,
            AUTHOR_NAME,
            AUTHOR_FOLLOWERS,
            AUTHOR_RATING,
            CAT_JAVA)));

        Long[] ids = inTransaction(s -> {
            Publication p = publicationRepository.findByFullTextUrl(URL_1).orElseThrow();
            return new Long[]{p.getId(), p.getInfo().getId()};
        });

        syncService.saveOrUpdateArticles(List.of(dto(
            URL_1,
            TITLE_NEW,
            VIEWS_5000,
            AUTHOR_NAME,
            AUTHOR_FOLLOWERS_UPDATED,
            AUTHOR_RATING_UPDATED,
            CAT_JAVA)));

        assertSoftly(softly -> {
            softly.assertThat(count(Publication.class))
                .as("дубликата статьи нет")
                .isEqualTo(EXPECTED_ONE);
            softly.assertThat(count(Info.class)).isEqualTo(EXPECTED_ONE);
            softly.assertThat(count(Author.class)).isEqualTo(EXPECTED_ONE);
            softly.assertThat(count(Category.class)).isEqualTo(EXPECTED_ONE);
        });
        runInTransaction(s -> {
            Publication p = publicationRepository.findByFullTextUrl(URL_1).orElseThrow();
            Author author = authorRepository.findByNickname(AUTHOR_NICKNAME).orElseThrow();

            assertSoftly(softly -> {
                softly.assertThat(p.getId())
                    .as("PK статьи сохранен")
                    .isEqualTo(ids[0]);
                softly.assertThat(p.getInfo().getId())
                    .as("PK инфо сохранен")
                    .isEqualTo(ids[1]);
                softly.assertThat(p.getViewsCount()).isEqualTo(VIEWS_5000);
                softly.assertThat(p.getTitle()).isEqualTo(TITLE_NEW);
                softly.assertThat(author.getFollowersCount()).isEqualTo(AUTHOR_FOLLOWERS_UPDATED);
                softly.assertThat(new BigDecimal(AUTHOR_RATING_UPDATED).compareTo(author.getRating()))
                    .as("rating обновлен")
                    .isZero();
            });
        });
    }

    @Test
    void givenSameBatchTwice_whenSyncRepeatedly_thenDataIsIdempotent() {
        List<ParsedPublicationDto> batch = List.of(dto(
            URL_1,
            TITLE_1,
            VIEWS_100,
            AUTHOR_NAME,
            AUTHOR_FOLLOWERS,
            AUTHOR_RATING,
            CAT_JAVA,
            CAT_TESTING));

        syncService.saveOrUpdateArticles(batch);
        syncService.saveOrUpdateArticles(batch);
        syncService.saveOrUpdateArticles(batch);

        assertSoftly(softly -> {
            softly.assertThat(count(Publication.class)).isEqualTo(EXPECTED_ONE);
            softly.assertThat(count(Author.class)).isEqualTo(EXPECTED_ONE);
            softly.assertThat(count(Category.class)).isEqualTo(EXPECTED_TWO);
            softly.assertThat(joinTableRows())
                .as("связующая таблица не накапливает дубликатов")
                .isEqualTo(EXPECTED_TWO);
        });
    }

    @Test
    void givenInvalidArticle_whenSync_thenRollsBackEverything() {
        ParsedPublicationDto broken = dto(
            URL_1,
            TITLE_BROKEN,
            VIEWS_100,
            AUTHOR_NAME,
            AUTHOR_FOLLOWERS,
            AUTHOR_RATING,
            CAT_JAVA,
            CAT_TESTING);

        assertThatCode(() -> syncService.saveOrUpdateArticles(List.of(broken)))
            .as("сервис ловит исключение и не пробрасывает его")
            .doesNotThrowAnyException();

        assertSoftly(softly -> {
            softly.assertThat(count(Publication.class)).isEqualTo(EXPECTED_ZERO);
            softly.assertThat(count(Info.class)).isEqualTo(EXPECTED_ZERO);
            softly.assertThat(count(Author.class))
                .as("автор из откатившейся транзакции не должен остаться")
                .isEqualTo(EXPECTED_ZERO);
            softly.assertThat(count(Category.class))
                .as("категории из откатившейся транзакции не должны остаться")
                .isEqualTo(EXPECTED_ZERO);
            softly.assertThat(joinTableRows()).isEqualTo(EXPECTED_ZERO);
        });
    }

    @Test
    void givenBrokenAndGoodArticles_whenSync_thenGoodOneIsSaved() {
        ParsedPublicationDto broken = dto(
            URL_1,
            TITLE_BROKEN,
            VIEWS_1,
            AUTHOR_NAME,
            AUTHOR_FOLLOWERS,
            AUTHOR_RATING,
            CAT_JAVA);
        ParsedPublicationDto good = dto(
            URL_2,
            TITLE_GOOD,
            VIEWS_2,
            AUTHOR_NAME,
            AUTHOR_FOLLOWERS,
            AUTHOR_RATING,
            CAT_JAVA);

        syncService.saveOrUpdateArticles(List.of(broken, good));

        assertSoftly(softly -> {
            softly.assertThat(count(Publication.class)).isEqualTo(EXPECTED_ONE);
            softly.assertThat(count(Author.class)).isEqualTo(EXPECTED_ONE);
            softly.assertThat(count(Category.class)).isEqualTo(EXPECTED_ONE);
        });
        runInTransaction(s -> assertSoftly(softly -> {
            softly.assertThat(publicationRepository.findByFullTextUrl(URL_2))
                .as("валидная статья сохранена")
                .isPresent();
            softly.assertThat(publicationRepository.findByFullTextUrl(URL_1))
                .as("невалидная статья не сохранена")
                .isEmpty();
        }));
    }
}
