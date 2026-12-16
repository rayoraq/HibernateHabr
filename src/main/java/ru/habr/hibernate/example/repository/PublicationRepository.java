package ru.habr.hibernate.example.repository;

import org.hibernate.SessionFactory;
import ru.habr.hibernate.example.entity.Publication;

import java.util.List;
import java.util.Optional;

public class PublicationRepository extends BaseRepository<Publication, Long> {
    public PublicationRepository(SessionFactory sessionFactory) {
        super(sessionFactory, Publication.class);
    }

    public Optional<Publication> findByFullTextUrl(String url) {
        return getSession().createQuery(
                "SELECT p FROM Publication p " +
                    "JOIN FETCH p.info " +
                    "WHERE p.info.fullTextUrl = :url",
                Publication.class
            )
            .setParameter("url", url)
            .uniqueResultOptional();
    }
}
