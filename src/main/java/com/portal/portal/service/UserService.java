package com.portal.portal.service;

import com.portal.portal.exception.BadRequestException;
import com.portal.portal.models.persistence.Restaurant;
import com.portal.portal.models.persistence.User;
import com.portal.portal.models.request.CreateUserRequest;
import com.portal.portal.models.request.UpdateUserRequest;
import com.portal.portal.models.response.PageResponse;
import com.portal.portal.models.response.UserResponse;
import com.portal.portal.repository.RestaurantRepository;
import com.portal.portal.repository.UserRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RestaurantRepository restaurantRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        // Validate password and confirm password match
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match");
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("User with username '" + request.getUsername() + "' already exists");
        }

        Restaurant restaurant = restaurantRepository.findByIdAndDeletedAtIsNull(request.getRestaurantId())
                .orElseThrow(() -> new BadRequestException("Restaurant with id '" + request.getRestaurantId() + "' not found"));

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRestaurant(restaurant);

        User savedUser = userRepository.save(user);
        return mapToResponse(savedUser);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<User> userPage = userRepository.findByDeletedAtIsNull(pageable);
        
        List<UserResponse> content = userPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        
        return new PageResponse<>(
                content,
                userPage.getNumber(),
                userPage.getSize(),
                userPage.getTotalElements(),
                userPage.getTotalPages(),
                userPage.isFirst(),
                userPage.isLast()
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getByRestaurantId(Long restaurantId, int page, int size) {
        // Validate restaurant exists
        restaurantRepository.findByIdAndDeletedAtIsNull(restaurantId)
                .orElseThrow(() -> new BadRequestException("Restaurant with id '" + restaurantId + "' not found"));

        Pageable pageable = PageRequest.of(page, size);
        Page<User> userPage = userRepository.findByRestaurantIdAndDeletedAtIsNull(restaurantId, pageable);
        
        List<UserResponse> content = userPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        
        return new PageResponse<>(
                content,
                userPage.getNumber(),
                userPage.getSize(),
                userPage.getTotalElements(),
                userPage.getTotalPages(),
                userPage.isFirst(),
                userPage.isLast()
        );
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        User user = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BadRequestException("User with id '" + id + "' not found"));
        return mapToResponse(user);
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match");
        }

        User user = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BadRequestException("User with id '" + id + "' not found"));

        if (userRepository.existsByUsernameAndIdNot(request.getUsername(), id)) {
            throw new BadRequestException("User with username '" + request.getUsername() + "' already exists");
        }

        Restaurant restaurant = restaurantRepository.findByIdAndDeletedAtIsNull(request.getRestaurantId())
                .orElseThrow(() -> new BadRequestException("Restaurant with id '" + request.getRestaurantId() + "' not found"));

        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRestaurant(restaurant);

        User updatedUser = userRepository.save(user);
        return mapToResponse(updatedUser);
    }

    @Transactional
    public void delete(Long id) {
        User user = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BadRequestException("User with id '" + id + "' not found"));

        user.setDeletedAt(OffsetDateTime.now());
        userRepository.save(user);
    }

    private UserResponse mapToResponse(User user) {
        Restaurant restaurant = user.getRestaurant();
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                restaurant != null ? restaurant.getId() : null,
                restaurant != null ? restaurant.getName() : null,
                restaurant != null ? restaurant.getCode() : null,
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getDeletedAt()
        );
    }
}

