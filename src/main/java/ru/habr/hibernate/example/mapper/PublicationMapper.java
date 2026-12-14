package ru.habr.hibernate.example.mapper;

import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Info;
import ru.habr.hibernate.example.entity.Publication;

import java.util.HashSet;
import java.util.Objects;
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

    public Publication toPublicationEntity(
        ParsedPublicationDto dto,
        Author author,
        Set<Category> categories
    ) {
        Publication publication = new Publication();
        publication.setTitle(dto.title());
        publication.setViewsCount(dto.viewsCount());
        publication.setReadingTime(dto.readingTime());

        Info info = new Info();
        info.setFullTextUrl(dto.fullTextUrl());
        publication.setInfo(info);//1:1
        author.addPublication(publication);//1:N
        categories.forEach(publication::addCategory);//M:N

        return publication;
    }

    public void updateAuthorEntity(
        Author existing,
        ParsedPublicationDto.ParsedAuthorDto dto
    ) {
        existing.setName(dto.name());
        existing.setRating(dto.rating());
        existing.setFollowersCount(dto.followersCount());
    }

    public void updateCategoryEntity(
        Category existing,
        ParsedPublicationDto.ParsedCategoryDto dto
    ) {
        existing.setTitle(dto.title());
    }

    public void updatePublicationEntity(
        Publication existing,
        ParsedPublicationDto dto,
        Author author,
        Set<Category> categories
    ) {
        existing.setTitle(dto.title());
        existing.setPublishedAt(dto.publishedAt());
        existing.setReadingTime(dto.readingTime());
        existing.setViewsCount(dto.viewsCount());
        existing.setPreviewText(dto.previewText());

        Info info = existing.getInfo();
        if (info == null) {
            info = new Info();
            existing.setInfo(info);
        }
        info.setImageUrl(dto.imageUrl());
        info.setFullTextUrl(dto.fullTextUrl());

        if (!Objects.equals(existing.getAuthor(), author)) {
            author.addPublication(existing);
        }

        for (Category old : new HashSet<>(existing.getCategories())) {
            if (!categories.contains(old)) {
                existing.removeCategory(old);
            }
        }
        for (Category wanted : categories) {
            if (!existing.getCategories().contains(wanted)) {
                existing.addCategory(wanted);
            }
        }
    }
}