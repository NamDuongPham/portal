package com.portal.portal.service;

import com.portal.portal.exception.BadRequestException;
import com.portal.portal.models.persistence.Ingredient;
import com.portal.portal.models.request.CreateIngredientRequest;
import com.portal.portal.models.request.UpdateIngredientRequest;
import com.portal.portal.models.response.IngredientResponse;
import com.portal.portal.models.response.PageResponse;
import com.portal.portal.repository.IngredientRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IngredientService {

    private final IngredientRepository ingredientRepository;

    public IngredientService(IngredientRepository ingredientRepository) {
        this.ingredientRepository = ingredientRepository;
    }

    @Transactional
    public IngredientResponse create(CreateIngredientRequest request) {
        if (ingredientRepository.existsByCode(request.getCode())) {
            throw new BadRequestException("Ingredient with code '" + request.getCode() + "' already exists");
        }

        Ingredient ingredient = new Ingredient();
        ingredient.setCode(request.getCode());
        ingredient.setName(request.getName());
        ingredient.setUnit(request.getUnit());

        Ingredient savedIngredient = ingredientRepository.save(ingredient);
        return mapToResponse(savedIngredient);
    }

    @Transactional(readOnly = true)
    public PageResponse<IngredientResponse> getAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Ingredient> ingredientPage = ingredientRepository.findByDeletedAtIsNull(pageable);
        
        List<IngredientResponse> content = ingredientPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        
        return new PageResponse<>(
                content,
                ingredientPage.getNumber(),
                ingredientPage.getSize(),
                ingredientPage.getTotalElements(),
                ingredientPage.getTotalPages(),
                ingredientPage.isFirst(),
                ingredientPage.isLast()
        );
    }

    @Transactional(readOnly = true)
    public IngredientResponse getById(Long id) {
        Ingredient ingredient = ingredientRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BadRequestException("Ingredient with id '" + id + "' not found"));
        return mapToResponse(ingredient);
    }

    @Transactional
    public IngredientResponse update(Long id, UpdateIngredientRequest request) {
        Ingredient ingredient = ingredientRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BadRequestException("Ingredient with id '" + id + "' not found"));

        if (ingredientRepository.existsByCodeAndIdNot(request.getCode(), id)) {
            throw new BadRequestException("Ingredient with code '" + request.getCode() + "' already exists");
        }

        ingredient.setCode(request.getCode());
        ingredient.setName(request.getName());
        ingredient.setUnit(request.getUnit());

        Ingredient updatedIngredient = ingredientRepository.save(ingredient);
        return mapToResponse(updatedIngredient);
    }

    @Transactional
    public void delete(Long id) {
        Ingredient ingredient = ingredientRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BadRequestException("Ingredient with id '" + id + "' not found"));

        ingredient.setDeletedAt(OffsetDateTime.now());
        ingredientRepository.save(ingredient);
    }

    private IngredientResponse mapToResponse(Ingredient ingredient) {
        return new IngredientResponse(
                ingredient.getId(),
                ingredient.getCode(),
                ingredient.getName(),
                ingredient.getUnit(),
                ingredient.getCreatedAt(),
                ingredient.getUpdatedAt(),
                ingredient.getDeletedAt()
        );
    }
}

