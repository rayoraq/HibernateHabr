package ru.habr.hibernate.example.service;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Info;
import ru.habr.hibernate.example.entity.Publication;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.AuthorRepository;
import ru.habr.hibernate.example.repository.CategoryRepository;
import ru.habr.hibernate.example.repository.PublicationRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class HabrSyncServiceTest {
    private static final String TITLE = "Заголовок";
    private static final LocalDateTime PUBLISHED_AT = LocalDateTime.of(2026, 12, 10, 10, 30);
    private static final int READING_TIME = 7;
    private static final String PREVIEW_TEXT = "Превью";
    private static final String IMAGE_URL = "https://habr.com/img.png";
    private static final String URL_1 = "https://habr.com/ru/articles/1/";
    private static final String URL_2 = "https://habr.com/ru/articles/2/";

    private static final String AUTHOR_NICKNAME = "anna";
    private static final String AUTHOR_NAME = "Анна";
    private static final BigDecimal AUTHOR_RATING = new BigDecimal("4.50");
    private static final int AUTHOR_FOLLOWERS = 100;

    private static final String CATEGORY_JAVA_SLUG = "java";
    private static final String CATEGORY_JAVA_TITLE = "Java";
    private static final String CATEGORY_TESTING_SLUG = "testing";
    private static final String CATEGORY_TESTING_TITLE = "Тестирование";

    private static final int EXPECTED_CATEGORIES = 2;
    private static final int INITIAL_VIEWS = 1;
    private static final int NEW_VIEWS = 1000;
    private static final int UPDATED_VIEWS = 9999;

    private static final long EXISTING_AUTHOR_ID = 1L;
    private static final long EXISTING_CATEGORY_JAVA_ID = 10L;
    private static final long EXISTING_CATEGORY_TESTING_ID = 11L;
    private static final long EXISTING_PUB_ID = 100L;
    private static final long EXISTING_INFO_ID = 200L;

    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;
    @Mock private AuthorRepository authorRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private PublicationRepository publicationRepository;
    @Spy private PublicationMapper publicationMapper = new PublicationMapper();
    private HabrSyncService syncService;

    @BeforeEach
    void setUp(){
        // Настройка цепочки получения сессии и транзакции Hibernate
        lenient().when(sessionFactory.getCurrentSession()).thenReturn(session);
        lenient().when(session.beginTransaction()).thenReturn(transaction);

        // Передача моков в конструктор сервиса
        syncService = new HabrSyncService(
            sessionFactory,
            authorRepository,
            categoryRepository,
            publicationRepository,
            publicationMapper
        );
    }

    private ParsedPublicationDto dto(
        String url,
        int views
    ) {
        return new ParsedPublicationDto(
            TITLE,
            PUBLISHED_AT,
            READING_TIME,
            views,
            PREVIEW_TEXT,
            IMAGE_URL,
            url,
            new ParsedPublicationDto.ParsedAuthorDto(
                AUTHOR_NICKNAME,
                AUTHOR_NAME,
                AUTHOR_RATING,
                AUTHOR_FOLLOWERS
            ),
            List.of(new ParsedPublicationDto.ParsedCategoryDto(
                CATEGORY_JAVA_SLUG,
                    CATEGORY_JAVA_TITLE
                ),
                new ParsedPublicationDto.ParsedCategoryDto(
                    CATEGORY_TESTING_SLUG,
                    CATEGORY_TESTING_TITLE
                )
            )
        );
    }

    private void stubSavesReturnArgument() {
        when(authorRepository.save(any(Author.class)))
            .thenAnswer(inv -> inv.getArgument(0));
        when(categoryRepository.save(any(Category.class)))
            .thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void givenNewDto_whenSaveOrUpdateArticles_thenSavesEntitiesAndCommits() {
        when(authorRepository.findByNickname(AUTHOR_NICKNAME))
            .thenReturn(Optional.empty());
        when(categoryRepository.findBySlug(anyString()))
            .thenReturn(Optional.empty());
        when(publicationRepository.findByFullTextUrl(URL_1))
            .thenReturn(Optional.empty());
        stubSavesReturnArgument();

        syncService.saveOrUpdateArticles(List.of(dto(URL_1, NEW_VIEWS)));

        verify(authorRepository).save(any(Author.class));
        verify(categoryRepository, times(EXPECTED_CATEGORIES))
            .save(any(Category.class));
        ArgumentCaptor<Publication> captor = ArgumentCaptor.forClass(Publication.class);
        verify(publicationRepository).save(captor.capture());
        Publication saved = captor.getValue();
        assertSoftly(softly -> {
            softly.assertThat(saved.getTitle()).isEqualTo(TITLE);
            softly.assertThat(saved.getCategories()).hasSize(EXPECTED_CATEGORIES);
            softly.assertThat(saved.getAuthor().getNickname()).isEqualTo(AUTHOR_NICKNAME);
        });
        InOrder order = inOrder(
            authorRepository,
            categoryRepository,
            publicationRepository,
            transaction
        );
        order.verify(authorRepository).save(any(Author.class));
        order.verify(categoryRepository, times(EXPECTED_CATEGORIES)).save(any(Category.class));
        order.verify(publicationRepository).save(any(Publication.class));
        order.verify(transaction).commit();
        verify(transaction, never()).rollback();
    }

    @Test
    void givenExistingArticle_whenSaveOrUpdateArticles_thenUpdatesWithoutDuplicates() {
        Author existingAuthor = new Author();
        existingAuthor.setId(EXISTING_AUTHOR_ID);
        existingAuthor.setNickname(AUTHOR_NICKNAME);
        Category javaCat = new Category();
        javaCat.setId(EXISTING_CATEGORY_JAVA_ID);
        javaCat.setSlug(CATEGORY_JAVA_SLUG);
        Category testCat = new Category();
        testCat.setId(EXISTING_CATEGORY_TESTING_ID);
        testCat.setSlug(CATEGORY_TESTING_SLUG);
        Publication existingPub = new Publication();
        existingPub.setId(EXISTING_PUB_ID);
        existingPub.setViewsCount(INITIAL_VIEWS);
        Info info = new Info();
        info.setId(EXISTING_INFO_ID);
        existingPub.setInfo(info);
        existingAuthor.addPublication(existingPub);
        when(authorRepository.findByNickname(AUTHOR_NICKNAME))
            .thenReturn(Optional.of(existingAuthor));
        when(categoryRepository.findBySlug(CATEGORY_JAVA_SLUG))
            .thenReturn(Optional.of(javaCat));
        when(categoryRepository.findBySlug(CATEGORY_TESTING_SLUG))
            .thenReturn(Optional.of(testCat));
        when(publicationRepository.findByFullTextUrl(URL_1))
            .thenReturn(Optional.of(existingPub));

        syncService.saveOrUpdateArticles(List.of(dto(URL_1, UPDATED_VIEWS)));

        verify(authorRepository, never()).save(any());
        verify(categoryRepository, never()).save(any());
        verify(publicationRepository, never()).save(any());
        verify(transaction).commit();
        verify(publicationMapper).updatePublicationEntity(
            eq(existingPub),
            any(ParsedPublicationDto.class),
            eq(existingAuthor),
            any()
        );
        assertSoftly(softly -> {
            softly.assertThat(existingPub.getId()).isEqualTo(EXISTING_PUB_ID);
            softly.assertThat(existingPub.getViewsCount()).isEqualTo(UPDATED_VIEWS);
            softly.assertThat(existingPub.getCategories()).hasSize(EXPECTED_CATEGORIES);
        });
    }

    @Test
    void givenSaveFailure_whenSaveOrUpdateArticles_thenRollsBack() {
        when(authorRepository.findByNickname(AUTHOR_NICKNAME))
            .thenReturn(Optional.empty());
        when(categoryRepository.findBySlug(anyString()))
            .thenReturn(Optional.empty());
        when(publicationRepository.findByFullTextUrl(URL_1))
            .thenReturn(Optional.empty());
        stubSavesReturnArgument();
        when(publicationRepository.save(any(Publication.class)))
            .thenThrow(new IllegalStateException("DB failure"));
        when(transaction.isActive()).thenReturn(true);

        assertThatCode(() -> syncService.saveOrUpdateArticles(List.of(dto(URL_1, INITIAL_VIEWS))))
            .doesNotThrowAnyException();

        verify(transaction).rollback();
        verify(transaction, never()).commit();
    }

    @Test
    void givenInactiveTransaction_whenSaveOrUpdateArticles_thenDoesNotRollback() {
        when(authorRepository.findByNickname(AUTHOR_NICKNAME))
            .thenThrow(new RuntimeException("DB failure"));
        when(transaction.isActive()).thenReturn(false);

        assertThatCode(() -> syncService.saveOrUpdateArticles(List.of(dto(URL_1, INITIAL_VIEWS))))
            .doesNotThrowAnyException();

        verify(transaction, never()).rollback();
        verify(transaction, never()).commit();
    }

    @Test
    void givenFirstArticleFails_whenSaveOrUpdateArticles_thenSecondArticleSucceeds() {
        when(authorRepository.findByNickname(AUTHOR_NICKNAME))
            .thenReturn(Optional.empty());
        when(categoryRepository.findBySlug(anyString()))
            .thenReturn(Optional.empty());
        when(publicationRepository.findByFullTextUrl(anyString()))
            .thenReturn(Optional.empty());
        stubSavesReturnArgument();
        when(publicationRepository.save(any(Publication.class)))
            .thenThrow(new RuntimeException("boom"))
            .thenAnswer(inv -> inv.getArgument(0));
        when(transaction.isActive()).thenReturn(true);

        syncService.saveOrUpdateArticles(List.of(
            dto(URL_1, INITIAL_VIEWS),
            dto(URL_2, INITIAL_VIEWS + 1)));

        verify(sessionFactory, times(2)).getCurrentSession();
        verify(transaction, times(1)).rollback();
        verify(transaction, times(1)).commit();
    }

    @Test
    void givenEmptyList_whenSaveOrUpdateArticles_thenDoesNothing() {
        syncService.saveOrUpdateArticles(List.of());

        verify(sessionFactory, never()).getCurrentSession();
        verifyNoInteractions(authorRepository, categoryRepository, publicationRepository);
    }
}
