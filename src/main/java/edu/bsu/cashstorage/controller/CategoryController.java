package edu.bsu.cashstorage.controller;

import edu.bsu.cashstorage.api.APIs;
import edu.bsu.cashstorage.dto.category.CategoryDTO;
import edu.bsu.cashstorage.dto.category.CategoryInputDTO;
import edu.bsu.cashstorage.dto.category.ListCategoryDTO;
import edu.bsu.cashstorage.dto.category.SimpleCategoryDTO;
import edu.bsu.cashstorage.entity.Category;
import edu.bsu.cashstorage.entity.User;
import edu.bsu.cashstorage.mapper.CategoryMapper;
import edu.bsu.cashstorage.service.CategoryService;
import edu.bsu.cashstorage.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(APIs.Server.API_V1_CATEGORIES)
public class CategoryController {
    private final CategoryService categoryService;
    private final UserService userService;
    private final CategoryMapper categoryMapper;

    @GetMapping
    public List<ListCategoryDTO> getAllCategories() {
        User user = userService.getCurrentUser();
        List<Category> categories = categoryService.getAllCategories(user.getId());
        return categoryMapper.toListDTO(categories);
    }

    @GetMapping(APIs.Server.ID_PATH)
    public CategoryDTO getCategory(@PathVariable(APIs.Params.ID) UUID categoryId) {
        Category category = categoryService.getCategory(categoryId);
        return categoryMapper.toDTO(category);
    }

    @DeleteMapping(APIs.Server.ID_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable(APIs.Params.ID) UUID categoryId) {
        categoryService.deleteCategory(categoryId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SimpleCategoryDTO createCategory(@RequestBody CategoryInputDTO categoryDTO) {
        User user = userService.getCurrentUser();
        Category entity = categoryMapper.toEntity(categoryDTO, user.getId());
        Category createdCategory = categoryService.createCategory(entity);
        return categoryMapper.toSimpleDTO(createdCategory);
    }

    @PatchMapping(APIs.Server.ID_PATH)
    public SimpleCategoryDTO patchCategory(@PathVariable(APIs.Params.ID) UUID categoryId,
                                           @RequestBody CategoryInputDTO categoryDTO) {
        User user = userService.getCurrentUser();
        Category updated = categoryMapper.toEntity(categoryDTO, user.getId());
        Category patchedCategory = categoryService.patchCategory(categoryId, updated);
        return categoryMapper.toSimpleDTO(patchedCategory);
    }
}