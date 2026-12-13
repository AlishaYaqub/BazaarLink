package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.APIException;
import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Category;
import com.ecommerce.project.payload.CategoryDTO;
import com.ecommerce.project.payload.CategoryResponse;
import com.ecommerce.project.repositories.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CategoryServiceImpl implements CategoryService {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AuditService auditService;

    private CategoryDTO toDto(Category c) {
        return new CategoryDTO(c.getCategoryId(), c.getCategoryName());
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getAllCategories(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortByAndOrder = "desc".equalsIgnoreCase(sortOrder)
                ? Sort.by("categoryId").descending()
                : Sort.by("categoryId").ascending();
        if ("categoryName".equals(sortBy) || "categoryId".equals(sortBy)) {
            sortByAndOrder = "desc".equalsIgnoreCase(sortOrder)
                    ? Sort.by(sortBy).descending()
                    : Sort.by(sortBy).ascending();
        }

        Pageable pageDetails = PageRequest.of(Math.max(0, pageNumber), Math.min(100, Math.max(1, pageSize)), sortByAndOrder);
        Page<Category> categoryPage = categoryRepository.findAll(pageDetails);

        List<CategoryDTO> categoryDTOS = categoryPage.getContent().stream()
                .map(this::toDto)
                .toList();

        CategoryResponse categoryResponse = new CategoryResponse();
        categoryResponse.setContent(categoryDTOS);
        categoryResponse.setPageNumber(categoryPage.getNumber());
        categoryResponse.setPageSize(categoryPage.getSize());
        categoryResponse.setTotalElements(categoryPage.getTotalElements());
        categoryResponse.setTotalPages(categoryPage.getTotalPages());
        categoryResponse.setLastPage(categoryPage.isLast());
        return categoryResponse;
    }

    @Override
    @Transactional
    public CategoryDTO createCategory(CategoryDTO categoryDTO) {
        String name = categoryDTO.getCategoryName().trim();
        Category existing = categoryRepository.findByCategoryName(name);
        if (existing != null) {
            throw new APIException("Category with the name " + name + " already exists.");
        }
        Category category = new Category();
        category.setCategoryName(name);
        category.setSlug(name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-"));
        Category saved = categoryRepository.save(category);
        auditService.record("CATEGORY_CREATED", "CATEGORY", String.valueOf(saved.getCategoryId()), "SUCCESS", name);
        return toDto(saved);
    }

    @Override
    @Transactional
    public CategoryDTO deleteCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));
        if (category.getProducts() != null && !category.getProducts().isEmpty()) {
            throw new APIException("Cannot delete category that still has products assigned.");
        }
        categoryRepository.delete(category);
        auditService.record("CATEGORY_DELETED", "CATEGORY", String.valueOf(categoryId), "SUCCESS", category.getCategoryName());
        return toDto(category);
    }

    @Override
    @Transactional
    public CategoryDTO updateCategory(CategoryDTO categoryDTO, Long categoryId) {
        Category savedCategory = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));
        String name = categoryDTO.getCategoryName().trim();
        savedCategory.setCategoryName(name);
        savedCategory.setSlug(name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-"));
        savedCategory = categoryRepository.save(savedCategory);
        auditService.record("CATEGORY_UPDATED", "CATEGORY", String.valueOf(categoryId), "SUCCESS", name);
        return toDto(savedCategory);
    }
}
