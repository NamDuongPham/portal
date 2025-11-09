package com.portal.portal.repository;

import com.portal.portal.models.persistence.Restaurant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
    Optional<Restaurant> findByCode(String code);
    Optional<Restaurant> findByIdAndDeletedAtIsNull(Long id);
    List<Restaurant> findByDeletedAtIsNull();
    Page<Restaurant> findByDeletedAtIsNull(Pageable pageable);
    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, Long id);
}

