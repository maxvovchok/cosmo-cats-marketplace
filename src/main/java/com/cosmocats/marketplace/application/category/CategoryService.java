package com.cosmocats.marketplace.application.category;

import com.cosmocats.marketplace.domain.category.Category;
import java.util.List;

public interface CategoryService {

    List<Category> getCategories();

    Category getCategory(Long id);

    Category createCategory(String name);

    Category renameCategory(Long id, String name);

    void deleteCategory(Long id);
}
