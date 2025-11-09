package com.portal.portal.service;

import com.portal.portal.exception.BadRequestException;
import com.portal.portal.models.persistence.Restaurant;
import com.portal.portal.models.request.CreateRestaurantRequest;
import com.portal.portal.models.request.UpdateRestaurantRequest;
import com.portal.portal.models.response.PageResponse;
import com.portal.portal.models.response.RestaurantResponse;
import com.portal.portal.repository.RestaurantRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;

    public RestaurantService(RestaurantRepository restaurantRepository) {
        this.restaurantRepository = restaurantRepository;
    }

    @Transactional
    public RestaurantResponse create(CreateRestaurantRequest request) {
        if (restaurantRepository.existsByCode(request.getCode())) {
            throw new BadRequestException("Restaurant with code '" + request.getCode() + "' already exists");
        }

        Restaurant restaurant = new Restaurant();
        restaurant.setCode(request.getCode());
        restaurant.setName(request.getName());
        restaurant.setAddress(request.getAddress());

        Restaurant savedRestaurant = restaurantRepository.save(restaurant);
        return mapToResponse(savedRestaurant);
    }

    @Transactional(readOnly = true)
    public PageResponse<RestaurantResponse> getAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Restaurant> restaurantPage = restaurantRepository.findByDeletedAtIsNull(pageable);
        
        List<RestaurantResponse> content = restaurantPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        
        return new PageResponse<>(
                content,
                restaurantPage.getNumber(),
                restaurantPage.getSize(),
                restaurantPage.getTotalElements(),
                restaurantPage.getTotalPages(),
                restaurantPage.isFirst(),
                restaurantPage.isLast()
        );
    }

    @Transactional(readOnly = true)
    public RestaurantResponse getById(Long id) {
        Restaurant restaurant = restaurantRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BadRequestException("Restaurant with id '" + id + "' not found"));
        return mapToResponse(restaurant);
    }

    @Transactional
    public RestaurantResponse update(Long id, UpdateRestaurantRequest request) {
        Restaurant restaurant = restaurantRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BadRequestException("Restaurant with id '" + id + "' not found"));

        if (restaurantRepository.existsByCodeAndIdNot(request.getCode(), id)) {
            throw new BadRequestException("Restaurant with code '" + request.getCode() + "' already exists");
        }

        restaurant.setCode(request.getCode());
        restaurant.setName(request.getName());
        restaurant.setAddress(request.getAddress());

        Restaurant updatedRestaurant = restaurantRepository.save(restaurant);
        return mapToResponse(updatedRestaurant);
    }

    @Transactional
    public void delete(Long id) {
        Restaurant restaurant = restaurantRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BadRequestException("Restaurant with id '" + id + "' not found"));

        restaurant.setDeletedAt(OffsetDateTime.now());
        restaurantRepository.save(restaurant);
    }

    private RestaurantResponse mapToResponse(Restaurant restaurant) {
        return new RestaurantResponse(
                restaurant.getId(),
                restaurant.getCode(),
                restaurant.getName(),
                restaurant.getAddress(),
                restaurant.getCreatedAt(),
                restaurant.getUpdatedAt(),
                restaurant.getDeletedAt()
        );
    }
}

