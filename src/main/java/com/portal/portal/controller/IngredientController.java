package com.portal.portal.controller;

import com.portal.portal.models.request.CreateIngredientRequest;
import com.portal.portal.models.request.UpdateIngredientRequest;
import com.portal.portal.models.response.IngredientResponse;
import com.portal.portal.models.response.PageResponse;
import com.portal.portal.service.IngredientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ingredients")
@Tag(name = "Ingredients", description = "API for ingredient management")
@SecurityRequirement(name = "Bearer Authentication")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    @PostMapping
    @Operation(summary = "Create ingredient", description = "Create a new ingredient")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Ingredient created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input or code already exists"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<IngredientResponse> create(@Valid @RequestBody CreateIngredientRequest request) {
        IngredientResponse response = ingredientService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Get all ingredients", description = "Get paginated list of all ingredients")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully retrieved list"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<PageResponse<IngredientResponse>> getAll(
            @Parameter(description = "Page number (0-indexed)", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size", example = "10") @RequestParam(defaultValue = "10") int size) {
        PageResponse<IngredientResponse> response = ingredientService.getAll(page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get ingredient by ID", description = "Get ingredient details by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully retrieved ingredient"),
        @ApiResponse(responseCode = "400", description = "Ingredient not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<IngredientResponse> getById(
            @Parameter(description = "Ingredient ID", example = "1") @PathVariable Long id) {
        IngredientResponse response = ingredientService.getById(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update ingredient", description = "Update ingredient information")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Ingredient updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input or ingredient not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<IngredientResponse> update(
            @Parameter(description = "Ingredient ID", example = "1") @PathVariable Long id,
            @Valid @RequestBody UpdateIngredientRequest request) {
        IngredientResponse response = ingredientService.update(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete ingredient", description = "Soft delete an ingredient")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Ingredient deleted successfully"),
        @ApiResponse(responseCode = "400", description = "Ingredient not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "Ingredient ID", example = "1") @PathVariable Long id) {
        ingredientService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

