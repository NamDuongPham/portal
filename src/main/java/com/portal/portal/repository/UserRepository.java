package com.portal.portal.repository;

import com.portal.portal.models.persistence.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByIdAndDeletedAtIsNull(Long id);
    List<User> findByDeletedAtIsNull();
    Page<User> findByDeletedAtIsNull(Pageable pageable);
    List<User> findByRestaurantIdAndDeletedAtIsNull(Long restaurantId);
    Page<User> findByRestaurantIdAndDeletedAtIsNull(Long restaurantId, Pageable pageable);
    boolean existsByUsername(String username);
    boolean existsByUsernameAndIdNot(String username, Long id);
}

