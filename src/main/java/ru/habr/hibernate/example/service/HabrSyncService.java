package ru.habr.hibernate.example.service;

import lombok.extern.slf4j.Slf4j;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.AuthorRepository;
import ru.habr.hibernate.example.repository.CategoryRepository;
import ru.habr.hibernate.example.repository.PublicationRepository;

import java.util.List;
import java.util.Set;

@Slf4j
public class HabrSyncService {
    private final SessionFactory sessionFactory;
    private final AuthorSynchronizer authorSync;
    private final CategorySynchronizer categorySync;
    private final PublicationSynchronizer publicationSync;


    public HabrSyncService(
        SessionFactory sessionFactory,
        AuthorRepository authorRepository,
        CategoryRepository categoryRepository,
        PublicationRepository publicationRepository,
        PublicationMapper publicationMapper
    ) {
        this.sessionFactory = sessionFactory;
        this.authorSync = new AuthorSynchronizer(authorRepository, publicationMapper);
        this.categorySync = new CategorySynchronizer(categoryRepository, publicationMapper);
        this.publicationSync = new PublicationSynchronizer(publicationRepository, publicationMapper);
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
            Author author = authorSync.sync(dto.author());
            Set<Category> categories = categorySync.sync(dto.categories());
            publicationSync.sync(dto, author, categories);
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

}