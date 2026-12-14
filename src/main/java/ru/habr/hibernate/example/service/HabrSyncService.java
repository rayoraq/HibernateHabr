package ru.habr.hibernate.example.service;

import lombok.extern.slf4j.Slf4j;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Publication;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.AuthorRepository;
import ru.habr.hibernate.example.repository.CategoryRepository;
import ru.habr.hibernate.example.repository.PublicationRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
public class HabrSyncService {
    private final SessionFactory sessionFactory;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final PublicationRepository publicationRepository;
    private final PublicationMapper publicationMapper;

    public HabrSyncService(
        SessionFactory sessionFactory,
        AuthorRepository authorRepository,
        CategoryRepository categoryRepository,
        PublicationRepository publicationRepository,
        PublicationMapper publicationMapper
    ) {
        this.sessionFactory = sessionFactory;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.publicationRepository = publicationRepository;
        this.publicationMapper = publicationMapper;
    }

    public void saveOrUpdateArticles(List<ParsedPublicationDto> dtos) {
        for (ParsedPublicationDto dto : dtos) {
            saveOrUpdateSingleArticle(dto);
        }
    }

    private void saveOrUpdateSingleArticle(ParsedPublicationDto dto) {
        Session session = sessionFactory.getCurrentSession();
        Transaction transaction = session.beginTransaction();
        try {
            Author author = processAuthor(dto);
            Set<Category> categories = processCategory(dto);
            processPublication(dto, author, categories);
            transaction.commit();
        } catch (Exception exception) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            log.error(
                "Ошибка при синхронизации статьи [{}]: {}",
                dto.fullTextUrl(),
                exception.getMessage(),
                exception
            );
        }
    }

    private Author processAuthor(ParsedPublicationDto dto) {
        return authorRepository.findByNickname(
                dto.author().nickname())
            .map(existingAuthor -> {
                publicationMapper.updateAuthorEntity(
                    existingAuthor,
                    dto.author()
                );
                return existingAuthor;
            })
            .orElseGet(() -> {
                Author newAuthor = publicationMapper.toAuthorEntity(dto.author());
                return authorRepository.save(newAuthor);
            });
    }

    private Set<Category> processCategory(ParsedPublicationDto dto) {
        Set<Category> categories = new HashSet<>();
        for (ParsedPublicationDto.ParsedCategoryDto catDto : dto.categories()) {
            Category category = categoryRepository.findBySlug(catDto.slug())
                .map(existingCategory -> {
                    publicationMapper.updateCategoryEntity(
                        existingCategory,
                        catDto
                    );
                    return existingCategory;
                })
                .orElseGet(() -> {
                    Category newCategory = publicationMapper.toCategoryEntity(catDto);
                    return categoryRepository.save(newCategory);
                });
            categories.add(category);
        }
        return categories;
    }

    private void processPublication(
        ParsedPublicationDto dto,
        Author author,
        Set<Category> categories
    ) {
        publicationRepository.findByFullTextUrl(dto.fullTextUrl())
            .ifPresentOrElse(
                existingPub -> publicationMapper.updatePublicationEntity(
                    existingPub,
                    dto,
                    author,
                    categories
                ),
                () -> {
                    Publication newPub = publicationMapper.toPublicationEntity(
                        dto,
                        author,
                        categories
                    );
                    publicationRepository.save(newPub);
                }
            );
    }
}