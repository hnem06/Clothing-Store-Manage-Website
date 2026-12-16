package com.cuahang.quanao.repository;

import com.cuahang.quanao.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findBySlug(String slug);
    List<Category> findByParentIsNullAndIsActiveTrue();
    List<Category> findByParentIdAndIsActiveTrue(Long parentId);
    List<Category> findByIsActiveTrue();
    boolean existsByNameIgnoreCaseAndIsActiveTrue(String name);
    boolean existsByNameIgnoreCaseAndIsActiveTrueAndIdNot(String name, Long id);
    boolean existsBySlug(String slug);
}
