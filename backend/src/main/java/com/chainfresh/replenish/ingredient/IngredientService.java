package com.chainfresh.replenish.ingredient;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chainfresh.replenish.common.BusinessException;
import com.chainfresh.replenish.common.PageResult;
import com.chainfresh.replenish.supplier.Supplier;
import com.chainfresh.replenish.supplier.SupplierMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class IngredientService {

    private final IngredientMapper ingredientMapper;
    private final IngredientSupplyTermMapper termMapper;
    private final SupplierMapper supplierMapper;

    public IngredientService(IngredientMapper ingredientMapper, IngredientSupplyTermMapper termMapper,
                             SupplierMapper supplierMapper) {
        this.ingredientMapper = ingredientMapper;
        this.termMapper = termMapper;
        this.supplierMapper = supplierMapper;
    }

    public PageResult<IngredientDtos.IngredientView> list(long page, long size, String keyword,
                                                         String category, Boolean active) {
        LambdaQueryWrapper<Ingredient> query = Wrappers.lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            query.and(w -> w.like(Ingredient::getName, trimmed).or().like(Ingredient::getSkuCode, trimmed));
        }
        if (StringUtils.hasText(category)) {
            query.eq(Ingredient::getCategory, category.trim());
        }
        if (active != null) {
            query.eq(Ingredient::getIsActive, active);
        }
        query.orderByAsc(Ingredient::getId);
        Page<Ingredient> result = ingredientMapper.selectPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 100)), query);
        return PageResult.of(result, toViews(result.getRecords()));
    }

    public IngredientDtos.IngredientView get(Long id) {
        return toViews(List.of(requireIngredient(id))).getFirst();
    }

    @Transactional
    public IngredientDtos.IngredientView create(IngredientDtos.IngredientRequest request) {
        String skuCode = request.skuCode().trim().toUpperCase();
        if (ingredientMapper.selectCount(Wrappers.<Ingredient>lambdaQuery().eq(Ingredient::getSkuCode, skuCode)) > 0) {
            throw BusinessException.conflict("食材编码已存在");
        }
        Ingredient ingredient = new Ingredient();
        apply(ingredient, request, skuCode);
        ingredient.setIsActive(request.isActive() == null ? Boolean.TRUE : request.isActive());
        ingredientMapper.insert(ingredient);
        upsertTerm(ingredient.getId(), request);
        return get(ingredient.getId());
    }

    @Transactional
    public IngredientDtos.IngredientView update(Long id, IngredientDtos.IngredientRequest request) {
        Ingredient ingredient = requireIngredient(id);
        String skuCode = request.skuCode().trim().toUpperCase();
        if (ingredientMapper.selectCount(Wrappers.<Ingredient>lambdaQuery()
                .eq(Ingredient::getSkuCode, skuCode).ne(Ingredient::getId, id)) > 0) {
            throw BusinessException.conflict("食材编码已存在");
        }
        apply(ingredient, request, skuCode);
        if (request.isActive() != null) {
            ingredient.setIsActive(request.isActive());
        }
        ingredientMapper.updateById(ingredient);
        upsertTerm(id, request);
        return get(id);
    }

    public Ingredient requireIngredient(Long id) {
        Ingredient ingredient = id == null ? null : ingredientMapper.selectById(id);
        if (ingredient == null) {
            throw BusinessException.notFound("食材不存在");
        }
        return ingredient;
    }

    private void apply(Ingredient ingredient, IngredientDtos.IngredientRequest request, String skuCode) {
        ingredient.setSkuCode(skuCode);
        ingredient.setName(request.name().trim());
        ingredient.setCategory(request.category().trim());
        ingredient.setUnit(request.unit().trim());
        ingredient.setShelfLifeDays(request.shelfLifeDays());
        ingredient.setStorageType(request.storageType());
        ingredient.setDescription(request.description() == null ? null : request.description().trim());
    }

    private void upsertTerm(Long ingredientId, IngredientDtos.IngredientRequest request) {
        Supplier supplier = supplierMapper.selectById(request.supplierId());
        if (supplier == null || !Boolean.TRUE.equals(supplier.getIsActive())) {
            throw BusinessException.badRequest("供应商不存在或已停用");
        }
        IngredientSupplyTerm term = termMapper.selectOne(Wrappers.<IngredientSupplyTerm>lambdaQuery()
                .eq(IngredientSupplyTerm::getIngredientId, ingredientId));
        boolean creating = term == null;
        if (creating) {
            term = new IngredientSupplyTerm();
            term.setIngredientId(ingredientId);
        }
        term.setSupplierId(request.supplierId());
        term.setBoxSpec(request.boxSpec().setScale(2, RoundingMode.HALF_UP));
        term.setMoqBoxes(request.moqBoxes());
        term.setLeadTimeDays(request.leadTimeDays());
        term.setUnitPrice(request.unitPrice().setScale(2, RoundingMode.HALF_UP));
        term.setIsActive(Boolean.TRUE);
        if (creating) {
            termMapper.insert(term);
        } else {
            termMapper.updateById(term);
        }
    }

    private List<IngredientDtos.IngredientView> toViews(List<Ingredient> ingredients) {
        if (ingredients.isEmpty()) {
            return List.of();
        }
        List<Long> ids = ingredients.stream().map(Ingredient::getId).toList();
        Map<Long, IngredientSupplyTerm> terms = termMapper.selectList(
                        Wrappers.<IngredientSupplyTerm>lambdaQuery().in(IngredientSupplyTerm::getIngredientId, ids))
                .stream()
                .collect(Collectors.toMap(IngredientSupplyTerm::getIngredientId, Function.identity(), (a, b) -> a));
        List<Long> supplierIds = terms.values().stream().map(IngredientSupplyTerm::getSupplierId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, Supplier> suppliers = supplierIds.isEmpty() ? Map.of()
                : supplierMapper.selectBatchIds(supplierIds).stream()
                .collect(Collectors.toMap(Supplier::getId, Function.identity()));
        return ingredients.stream().map(ingredient -> {
            IngredientSupplyTerm term = terms.get(ingredient.getId());
            Supplier supplier = term == null ? null : suppliers.get(term.getSupplierId());
            return new IngredientDtos.IngredientView(ingredient.getId(), ingredient.getSkuCode(),
                    ingredient.getName(), ingredient.getCategory(), ingredient.getUnit(),
                    ingredient.getShelfLifeDays(), ingredient.getStorageType(), ingredient.getDescription(),
                    ingredient.getIsActive(), term == null ? null : term.getId(),
                    term == null ? null : term.getSupplierId(), supplier == null ? null : supplier.getName(),
                    term == null ? null : term.getBoxSpec(), term == null ? null : term.getMoqBoxes(),
                    term == null ? null : term.getLeadTimeDays(), term == null ? null : term.getUnitPrice(),
                    ingredient.getUpdatedAt());
        }).toList();
    }
}
