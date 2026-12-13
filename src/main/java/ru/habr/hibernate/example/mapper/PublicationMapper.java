package ru.habr.hibernate.example.mapper;

import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Info;
import ru.habr.hibernate.example.entity.Publication;

import java.util.Set;

public class PublicationMapper {
    public Author toAuthorEntity(ParsedPublicationDto.ParsedAuthorDto dto) {
        Author author = new Author();
        author.setNickname(dto.nickname());
        author.setName(dto.name());
        author.setRating(dto.rating());
        author.setFollowersCount(dto.followersCount());
        return author;
    }

    public Category toCategoryEntity(ParsedPublicationDto.ParsedCategoryDto dto) {
        Category category = new Category();
        category.setSlug(dto.slug());
        category.setTitle(dto.title());
        return category;
    }

    public Publication toPublicationEntity(ParsedPublicationDto dto, Author author, Set<Category> categories) {
        Publication publication = new Publication();
        Info info = new Info();
        info.setFullTextUrl(dto.fullTextUrl());
        publication.setInfo(info);//1:1
        author.addPublication(publication);//1:N
        categories.forEach(publication::addCategories);//M:N
        return publication;
    }
}