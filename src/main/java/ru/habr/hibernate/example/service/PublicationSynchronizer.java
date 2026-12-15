package ru.habr.hibernate.example.service;

import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Publication;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.PublicationRepository;

import java.util.Optional;
import java.util.Set;

public class PublicationSynchronizer {
    private final PublicationRepository publicationRepository;
    private final PublicationMapper mapper;

    public PublicationSynchronizer(PublicationRepository publicationRepository, PublicationMapper mapper) {
        this.publicationRepository = publicationRepository;
        this.mapper = mapper;
    }

    public Publication sync(
        ParsedPublicationDto dto,
        Author author,
        Set<Category> categories
    ) {
        Optional<Publication> found = publicationRepository.findByFullTextUrl(dto.fullTextUrl());
        if (found.isPresent()) {
            Publication existing = found.get();
            mapper.updatePublicationEntity(existing, dto, author, categories);
            return existing;
        }
        Publication created = mapper.toPublicationEntity(dto, author, categories);
        publicationRepository.save(created);
        return created;
    }
}
