package com.example.ecom_proj.repository;

import com.example.ecom_proj.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByParentId(Long parentId);

    boolean existsBySlug(String slug);

    List<Category> findTop500ByOrderByNameAsc();
}
