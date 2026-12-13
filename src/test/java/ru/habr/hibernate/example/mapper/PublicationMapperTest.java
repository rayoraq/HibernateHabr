package ru.habr.hibernate.example.mapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Info;
import ru.habr.hibernate.example.entity.Publication;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class PublicationMapperTest {
    private static final String TITLE = "Заголовок";
    private static final int VIEWS_COUNT = 1000;
    private static final int READING_TIME = 7;
    private static final int EXPECTED_CATEGORIES = 2;
    private static final String FULL_TEXT_URL = "https://habr.com/ru/articles/1/";

    private PublicationMapper mapper;
    private ParsedPublicationDto dto;
    private Author author;
    private Set<Category> categories;

    @BeforeEach
    void setUp() {
        mapper = new PublicationMapper();
        dto = sampleDto();
        author = mapper.toAuthorEntity(dto.author());
        categories = dto.categories().stream()
            .map(mapper::toCategoryEntity)
            .collect(Collectors.toSet());
    }

    private ParsedPublicationDto sampleDto() {
        return sampleDto(TITLE, VIEWS_COUNT);
    }

    private ParsedPublicationDto sampleDto(String title, int views) {
        return new ParsedPublicationDto(
            title,
            LocalDateTime.of(2026, 12, 12, 12, 12),
            READING_TIME,
            views,
            "Превью статьи",
            "https://habr.com/img/1.png",
            FULL_TEXT_URL,
            new ParsedPublicationDto.ParsedAuthorDto("anna", "Анна", new BigDecimal("4.99"), 100),
            List.of(
                new ParsedPublicationDto.ParsedCategoryDto("java", "Java"),
                new ParsedPublicationDto.ParsedCategoryDto("testing", "Тестирование")
            )
        );
    }

    @Test
    void givenValidDto_whenToPublicationEntity_thenCopiesScalarFields() {
        Publication publication = mapper.toPublicationEntity(dto, author, categories);

        assertThat(publication.getTitle()).isEqualTo(TITLE);
        assertThat(publication.getViewsCount()).isEqualTo(VIEWS_COUNT);
        assertThat(publication.getReadingTime()).isEqualTo(READING_TIME);
    }

    @Test
    void givenDtoWithFullTextUrl_whenToPublicationEntity_thenLinksInfoBidirectionally() {
        Publication publication = mapper.toPublicationEntity(dto, author, categories);

        assertThat(publication.getInfo()).isNotNull();
        assertThat(publication.getInfo().getFullTextUrl()).isEqualTo(FULL_TEXT_URL);
        assertThat(publication.getInfo().getPublication()).isSameAs(publication);
    }

    @Test
    void givenMappedAuthor_whenToPublicationEntity_thenLinksAuthorBidirectionally() {
        Publication publication = mapper.toPublicationEntity(dto, author, categories);

        assertThat(publication.getAuthor()).isSameAs(author);
        assertThat(author.getPublications()).contains(publication);
    }

    @Test
    void givenMappedCategories_whenToPublicationEntity_thenLinksCategoriesBidirectionally() {
        Publication publication = mapper.toPublicationEntity(dto, author, categories);

        assertThat(publication.getCategories())
            .hasSize(EXPECTED_CATEGORIES)
            .allSatisfy(category ->
                assertThat(category.getPublications()).contains(publication));
    }

    @Test
    void updatePublicationEntity_keepsPrimaryKeys() {
        Author author = new Author();
        Publication existing = new Publication();
        existing.setId(42L);
        existing.setTitle("Старый заголовок");
        existing.setViewsCount(10);
        Info oldInfo = new Info();
        oldInfo.setId(7L);
        existing.setInfo(oldInfo);
        author.addPublication(existing);

        mapper.updatePublicationEntity(existing, sampleDto("Новый заголовок", 5000), author, new HashSet<>());

        assertThat(existing.getId()).isEqualTo(42L);
        assertThat(existing.getTitle()).isEqualTo("Новый заголовок");
        assertThat(existing.getViewsCount()).isEqualTo(5000);
        assertThat(existing.getInfo()).isSameAs(oldInfo);
        assertThat(existing.getInfo().getId()).isEqualTo(7L);
        assertThat(existing.getInfo().getImageUrl()).isEqualTo("https://habr.com/img/1.png");
    }

    @Test
    void updatePublicationEntity_synchronizesCategories() {
        Author author = new Author();
        Category oldCat = new Category();
        Category keptCat = new Category();
        Category newCat = new Category();
        Publication existing = new Publication();
        author.addPublication(existing);
        existing.addCategory(oldCat);
        existing.addCategory(keptCat);

        mapper.updatePublicationEntity(existing, sampleDto("T", 1), author, Set.of(keptCat, newCat));

        assertThat(existing.getCategories()).isEqualTo(Set.of(keptCat, newCat));
        assertThat(oldCat.getPublications()).doesNotContain(existing);
        assertThat(newCat.getPublications()).contains(existing);
    }

    @Test
    void toAuthorAndCategory_copyFields() {
        Author a = mapper.toAuthorEntity(new ParsedPublicationDto.ParsedAuthorDto(
            "ivan",
            "Иван",
            new BigDecimal("4.50"),
            100));
        assertThat(a.getNickname()).isEqualTo("ivan");
        assertThat(a.getRating()).isEqualTo(new BigDecimal("4.50"));
        assertThat(a.getFollowersCount()).isEqualTo(100);
        assertThat(a.getId()).isNull();

        Category c = mapper.toCategoryEntity(new ParsedPublicationDto.ParsedCategoryDto("java", "Java"));
        assertThat(c.getSlug()).isEqualTo("java");
        assertThat(c.getTitle()).isEqualTo("Java");
    }

    @Test
    void updateAuthorEntity_keepsNickname() {
        Author existing = new Author();
        existing.setId(5L);
        existing.setNickname("ivan");

        mapper.updateAuthorEntity(
            existing,
            new ParsedPublicationDto.ParsedAuthorDto("OTHER", "Иван П.", new BigDecimal("5.00"), 999));

        assertThat(existing.getNickname()).isEqualTo("ivan");
        assertThat(existing.getId()).isEqualTo(5L);
        assertThat(existing.getName()).isEqualTo("Иван П.");
        assertThat(existing.getFollowersCount()).isEqualTo(999);
    }
}
