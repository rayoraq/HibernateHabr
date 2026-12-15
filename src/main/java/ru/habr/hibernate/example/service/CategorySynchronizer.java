package ru.habr.hibernate.example.service;

import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.CategoryRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CategorySynchronizer {
    private final CategoryRepository categoryRepository;
    private final PublicationMapper mapper;

    public CategorySynchronizer(CategoryRepository categoryRepository, PublicationMapper mapper) {
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
    }

    public Set<Category> sync(List<ParsedPublicationDto.ParsedCategoryDto> dtos) {
        Set<Category> res = new HashSet<>();
        for (ParsedPublicationDto.ParsedCategoryDto dto : dtos) {
            Category category = categoryRepository.findBySlug(dto.slug())
                .map(existingCategory -> {
                    mapper.updateCategoryEntity(
                        existingCategory,
                        dto
                    );
                    return existingCategory;
                })
                .orElseGet(() -> categoryRepository.save(mapper.toCategoryEntity(dto)));
            res.add(category);
        }
        return res;
    }
}
