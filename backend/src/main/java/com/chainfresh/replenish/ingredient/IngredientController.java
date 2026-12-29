package com.chainfresh.replenish.ingredient;

import com.chainfresh.replenish.common.ApiResponse;
import com.chainfresh.replenish.common.PageResult;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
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
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    @GetMapping
    public ApiResponse<PageResult<IngredientDtos.IngredientView>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean active) {
        return ApiResponse.ok(ingredientService.list(page, size, keyword, category, active));
    }

    @GetMapping("/{id}")
    public ApiResponse<IngredientDtos.IngredientView> get(@PathVariable Long id) {
        return ApiResponse.ok(ingredientService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<IngredientDtos.IngredientView> create(
            @Valid @RequestBody IngredientDtos.IngredientRequest request) {
        return ApiResponse.ok(ingredientService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<IngredientDtos.IngredientView> update(
            @PathVariable Long id, @Valid @RequestBody IngredientDtos.IngredientRequest request) {
        return ApiResponse.ok(ingredientService.update(id, request));
    }
}
