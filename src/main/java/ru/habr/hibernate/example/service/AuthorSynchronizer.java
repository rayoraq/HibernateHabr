package ru.habr.hibernate.example.service;

import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.AuthorRepository;

public class AuthorSynchronizer {
    private final AuthorRepository authorRepository;
    private final PublicationMapper mapper;

    public AuthorSynchronizer(AuthorRepository authorRepository, PublicationMapper mapper) {
        this.authorRepository = authorRepository;
        this.mapper = mapper;
    }

    public Author sync(ParsedPublicationDto.ParsedAuthorDto dto) {
        return authorRepository.findByNickname(dto.nickname())
            .map(existing -> {
                mapper.updateAuthorEntity(
                    existing,
                    dto
                );
                return existing;
            })
            .orElseGet(() -> authorRepository.save(mapper.toAuthorEntity(dto)));
    }
}
