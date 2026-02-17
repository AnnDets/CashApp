package edu.bsu.cashstorage.service;

import edu.bsu.cashstorage.entity.Category;
import edu.bsu.cashstorage.mapper.CategoryMapper;
import edu.bsu.cashstorage.repository.CategoryRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @Transactional(readOnly = true)
    public List<Category> getAllCategories(UUID userId) {
        return categoryRepository.findByAuthor_Id(userId);
    }

    @Transactional(readOnly = true)
    public Category getCategory(UUID categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new EntityNotFoundException("Category not found"));
    }

    @Transactional
    public void deleteCategory(UUID categoryId) {
        categoryRepository.deleteById(categoryId);
    }

    @Transactional
    public Category createCategory(Category entity) {
        return categoryRepository.save(entity);
    }

    @Transactional
    public Category patchCategory(UUID categoryId, Category updated) {
        Category fromDB = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new EntityNotFoundException("Category not found"));
        categoryMapper.patchEntity(updated, fromDB);
        return categoryRepository.save(fromDB);
    }
}