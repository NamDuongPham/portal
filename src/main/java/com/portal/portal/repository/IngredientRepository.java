package com.portal.portal.repository;

import com.portal.portal.models.persistence.Ingredient;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IngredientRepository extends JpaRepository<Ingredient, Long> {
    Optional<Ingredient> findByCode(String code);
    Optional<Ingredient> findByIdAndDeletedAtIsNull(Long id);
    List<Ingredient> findByDeletedAtIsNull();
    Page<Ingredient> findByDeletedAtIsNull(Pageable pageable);
    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, Long id);
}

