package com.chainfresh.replenish.suggestion;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chainfresh.replenish.auth.User;
import com.chainfresh.replenish.auth.UserMapper;
import com.chainfresh.replenish.common.BusinessException;
import com.chainfresh.replenish.common.PageResult;
import com.chainfresh.replenish.ingredient.Ingredient;
import com.chainfresh.replenish.ingredient.IngredientMapper;
import com.chainfresh.replenish.ingredient.IngredientSupplyTerm;
import com.chainfresh.replenish.ingredient.IngredientSupplyTermMapper;
import com.chainfresh.replenish.inventory.Inventory;
import com.chainfresh.replenish.inventory.InventoryMapper;
import com.chainfresh.replenish.inventory.SalesDaily;
import com.chainfresh.replenish.inventory.SalesDailyMapper;
import com.chainfresh.replenish.security.AuthUser;
import com.chainfresh.replenish.security.CurrentUser;
import com.chainfresh.replenish.security.Role;
import com.chainfresh.replenish.store.Store;
import com.chainfresh.replenish.store.StoreMapper;
import com.chainfresh.replenish.supplier.Supplier;
import com.chainfresh.replenish.supplier.SupplierMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReplenishmentService {

    private final StoreMapper storeMapper;
    private final IngredientMapper ingredientMapper;
    private final IngredientSupplyTermMapper termMapper;
    private final SupplierMapper supplierMapper;
    private final InventoryMapper inventoryMapper;
    private final SalesDailyMapper salesDailyMapper;
    private final SuggestionMapper suggestionMapper;
    private final SuggestionAdjustmentMapper adjustmentMapper;
    private final UserMapper userMapper;
    private final ReplenishmentCalculator calculator;

    public ReplenishmentService(StoreMapper storeMapper, IngredientMapper ingredientMapper,
                                IngredientSupplyTermMapper termMapper, SupplierMapper supplierMapper,
                                InventoryMapper inventoryMapper, SalesDailyMapper salesDailyMapper,
                                SuggestionMapper suggestionMapper, SuggestionAdjustmentMapper adjustmentMapper,
                                UserMapper userMapper, ReplenishmentCalculator calculator) {
        this.storeMapper = storeMapper;
        this.ingredientMapper = ingredientMapper;
        this.termMapper = termMapper;
        this.supplierMapper = supplierMapper;
        this.inventoryMapper = inventoryMapper;
        this.salesDailyMapper = salesDailyMapper;
        this.suggestionMapper = suggestionMapper;
        this.adjustmentMapper = adjustmentMapper;
        this.userMapper = userMapper;
        this.calculator = calculator;
    }

    public PageResult<ReplenishmentDtos.SuggestionView> listSuggestions(ReplenishmentDtos.SuggestionQuery query,
                                                                       AuthUser user) {
        long page = Math.max(query.page(), 1);
        long size = Math.min(Math.max(query.size(), 1), 100);
        LocalDate date = query.date() == null ? LocalDate.now() : query.date();
        Long storeId = resolveListStoreId(user, query.storeId());
        String status = normalizeStatus(query.status(), SuggestionStatuses.SUGGESTION_STATUSES);

        LambdaQueryWrapper<Suggestion> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Suggestion::getSuggestionDate, date);
        if (storeId != null) {
            wrapper.eq(Suggestion::getStoreId, storeId);
        }
        if (status != null) {
            wrapper.eq(Suggestion::getStatus, status);
        }
        if (StringUtils.hasText(query.keyword())) {
            String keyword = query.keyword().trim();
            List<Long> ingredientIds = ingredientMapper.selectList(Wrappers.<Ingredient>lambdaQuery()
                            .and(w -> w.like(Ingredient::getName, keyword).or().like(Ingredient::getSkuCode, keyword)))
                    .stream().map(Ingredient::getId).toList();
            if (ingredientIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, page, size, 0);
            }
            wrapper.in(Suggestion::getIngredientId, ingredientIds);
        }
        wrapper.last("ORDER BY FIELD(status, 'PENDING_APPROVAL', 'REJECTED', 'OPEN', 'APPROVED'), id ASC");
        Page<Suggestion> result = suggestionMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result, toViews(result.getRecords()));
    }

    public ReplenishmentDtos.SuggestionDetail getSuggestion(Long id, AuthUser user) {
        Suggestion suggestion = requireSuggestion(id);
        checkStoreAccess(user, suggestion.getStoreId());
        List<SuggestionAdjustment> adjustments = adjustmentMapper.selectList(
                Wrappers.<SuggestionAdjustment>lambdaQuery()
                        .eq(SuggestionAdjustment::getSuggestionId, id)
                        .orderByDesc(SuggestionAdjustment::getCreatedAt)
                        .orderByDesc(SuggestionAdjustment::getId));
        return new ReplenishmentDtos.SuggestionDetail(
                toViews(List.of(suggestion)).getFirst(), toAdjustmentViews(adjustments));
    }

    public PageResult<ReplenishmentDtos.AdjustmentView> listAdjustments(String rawStatus, long page, long size,
                                                                        AuthUser user) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        String status = normalizeStatus(rawStatus, SuggestionStatuses.ADJUSTMENT_STATUSES);
        LambdaQueryWrapper<SuggestionAdjustment> wrapper = Wrappers.lambdaQuery();
        if (CurrentUser.hasRole(user, Role.MANAGER)) {
            if (user.storeId() == null) {
                throw BusinessException.forbidden("当前账号未绑定门店，请联系总部管理员");
            }
            List<Long> ownSuggestionIds = suggestionMapper.selectList(Wrappers.<Suggestion>lambdaQuery()
                            .select(Suggestion::getId).eq(Suggestion::getStoreId, user.storeId()))
                    .stream().map(Suggestion::getId).toList();
            if (ownSuggestionIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, safePage, safeSize, 0);
            }
            wrapper.in(SuggestionAdjustment::getSuggestionId, ownSuggestionIds)
                    .eq(SuggestionAdjustment::getRequestedBy, user.id());
        }
        if (status != null) {
            wrapper.eq(SuggestionAdjustment::getStatus, status);
        }
        wrapper.orderByDesc(SuggestionAdjustment::getCreatedAt).orderByDesc(SuggestionAdjustment::getId);
        Page<SuggestionAdjustment> result = adjustmentMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        return PageResult.of(result, toAdjustmentViews(result.getRecords()));
    }

    /**
     * 店长调整建议量。区间内自动通过，区间外进入待审批，且此时仍保留推荐量作为当前确认量。
     */
    @Transactional
    public ReplenishmentDtos.SuggestionDetail adjust(Long suggestionId, ReplenishmentDtos.AdjustRequest request,
                                                     AuthUser user) {
        if (!CurrentUser.hasRole(user, Role.MANAGER)) {
            throw BusinessException.forbidden("仅门店店长可以提交订货量调整");
        }
        String reason = request.reason() == null ? "" : request.reason().trim();
        if (reason.length() < 5 || reason.length() > 200) {
            throw BusinessException.badRequest("调整原因需为5-200个字符");
        }
        Suggestion suggestion = requireSuggestion(suggestionId);
        checkStoreAccess(user, suggestion.getStoreId());
        if (SuggestionStatuses.PENDING_APPROVAL.equals(suggestion.getStatus())) {
            throw BusinessException.conflict("该建议已有待审批的调整，请等待审批结果");
        }
        if (SuggestionStatuses.APPROVED.equals(suggestion.getStatus())) {
            throw BusinessException.conflict("该建议已确认，不能再次调整");
        }
        if (!SuggestionStatuses.OPEN.equals(suggestion.getStatus())
                && !SuggestionStatuses.REJECTED.equals(suggestion.getStatus())) {
            throw BusinessException.conflict("当前状态不允许调整");
        }
        BigDecimal qty = request.qty().setScale(2, RoundingMode.UNNECESSARY);
        boolean withinRange = qty.compareTo(suggestion.getLowerQty()) >= 0
                && qty.compareTo(suggestion.getUpperQty()) <= 0;
        LocalDateTime now = LocalDateTime.now();
        BigDecimal beforeQty = suggestion.getFinalQty() == null
                ? suggestion.getRecommendedQty() : suggestion.getFinalQty();

        SuggestionAdjustment adjustment = new SuggestionAdjustment();
        adjustment.setSuggestionId(suggestion.getId());
        adjustment.setBeforeQty(beforeQty);
        adjustment.setAfterQty(qty);
        adjustment.setReason(reason);
        adjustment.setRequestedBy(user.id());
        adjustment.setCreatedAt(now);

        suggestion.setAdjustedQty(qty);
        suggestion.setUpdatedAt(now);
        if (withinRange) {
            suggestion.setStatus(SuggestionStatuses.APPROVED);
            suggestion.setFinalQty(qty);
            adjustment.setStatus(SuggestionStatuses.ADJ_AUTO_APPROVED);
            adjustment.setReviewedAt(now);
            adjustment.setReviewComment("调整量位于建议区间内，系统自动通过");
        } else {
            suggestion.setStatus(SuggestionStatuses.PENDING_APPROVAL);
            adjustment.setStatus(SuggestionStatuses.ADJ_PENDING);
        }
        if (suggestionMapper.updateById(suggestion) == 0) {
            throw BusinessException.conflict("建议已被其他操作更新，请刷新后重试");
        }
        adjustmentMapper.insert(adjustment);
        return getSuggestion(suggestion.getId(), user);
    }

    @Transactional
    public ReplenishmentDtos.SuggestionDetail review(Long adjustmentId, ReplenishmentDtos.ReviewRequest request,
                                                      AuthUser user) {
        if (!CurrentUser.hasRole(user, Role.ADMIN, Role.SUPERVISOR)) {
            throw BusinessException.forbidden("仅总部管理员或区域督导可以审批超限调整");
        }
        String decision = request.decision().trim().toUpperCase();
        String comment = request.comment() == null ? "" : request.comment().trim();
        if (comment.length() > 200) {
            throw BusinessException.badRequest("审批意见最多200个字符");
        }
        if ("REJECT".equals(decision) && comment.isEmpty()) {
            throw BusinessException.badRequest("驳回调整时必须填写审批意见");
        }
        SuggestionAdjustment adjustment = adjustmentMapper.selectById(adjustmentId);
        if (adjustment == null) {
            throw BusinessException.notFound("审批记录不存在");
        }
        if (!SuggestionStatuses.ADJ_PENDING.equals(adjustment.getStatus())) {
            throw BusinessException.conflict("该审批记录已处理，请刷新");
        }
        if (Objects.equals(adjustment.getRequestedBy(), user.id())) {
            throw BusinessException.forbidden("审批人不能审批自己提交的调整");
        }
        Suggestion suggestion = requireSuggestion(adjustment.getSuggestionId());
        if (!SuggestionStatuses.PENDING_APPROVAL.equals(suggestion.getStatus())) {
            throw BusinessException.conflict("该建议当前不在待审批状态，请刷新");
        }
        boolean approve = "APPROVE".equals(decision);
        LocalDateTime now = LocalDateTime.now();
        adjustment.setStatus(approve ? SuggestionStatuses.ADJ_APPROVED : SuggestionStatuses.ADJ_REJECTED);
        adjustment.setReviewedBy(user.id());
        adjustment.setReviewedAt(now);
        adjustment.setReviewComment(comment.isEmpty() ? null : comment);

        suggestion.setStatus(approve ? SuggestionStatuses.APPROVED : SuggestionStatuses.REJECTED);
        suggestion.setFinalQty(approve ? adjustment.getAfterQty() : suggestion.getRecommendedQty());
        suggestion.setUpdatedAt(now);
        if (suggestionMapper.updateById(suggestion) == 0) {
            throw BusinessException.conflict("建议已被其他操作更新，请刷新后重试");
        }
        adjustmentMapper.updateById(adjustment);
        return getSuggestion(suggestion.getId(), user);
    }

    /**
     * 为门店生成指定日期的补货建议；同门店、同食材、同日期只生成一次，不覆盖已有人工调整。
     */
    @Transactional
    public ReplenishmentDtos.GenerationResult generate(ReplenishmentDtos.GenerateRequest request) {
        LocalDate date = request == null || request.date() == null ? LocalDate.now() : request.date();
        Long requestedStoreId = request == null ? null : request.storeId();
        List<Store> stores;
        if (requestedStoreId != null) {
            Store store = storeMapper.selectById(requestedStoreId);
            if (store == null) {
                throw BusinessException.notFound("门店不存在");
            }
            if (!Boolean.TRUE.equals(store.getIsActive())) {
                throw BusinessException.conflict("门店已停用，不能生成补货建议");
            }
            stores = List.of(store);
        } else {
            stores = storeMapper.selectList(Wrappers.<Store>lambdaQuery()
                    .eq(Store::getIsActive, true).orderByAsc(Store::getId));
        }
        if (stores.isEmpty()) {
            return new ReplenishmentDtos.GenerationResult(date, 0, 0, 0, 0);
        }
        List<Long> storeIds = stores.stream().map(Store::getId).toList();
        List<Ingredient> ingredients = ingredientMapper.selectList(Wrappers.<Ingredient>lambdaQuery()
                .eq(Ingredient::getIsActive, true).orderByAsc(Ingredient::getId));
        if (ingredients.isEmpty()) {
            return new ReplenishmentDtos.GenerationResult(date, stores.size(), 0, 0, 0);
        }
        Map<Long, IngredientSupplyTerm> terms = termMapper.selectList(Wrappers.<IngredientSupplyTerm>lambdaQuery()
                        .eq(IngredientSupplyTerm::getIsActive, true))
                .stream().collect(Collectors.toMap(IngredientSupplyTerm::getIngredientId, Function.identity(),
                        (first, second) -> first));
        Map<String, Inventory> inventories = inventoryMapper.selectList(Wrappers.<Inventory>lambdaQuery()
                        .in(Inventory::getStoreId, storeIds))
                .stream().collect(Collectors.toMap(inv -> key(inv.getStoreId(), inv.getIngredientId()),
                        Function.identity(), (first, second) -> first));
        Map<String, Map<LocalDate, BigDecimal>> salesByKey = new HashMap<>();
        LocalDate firstSalesDate = date.minusDays(7);
        List<SalesDaily> sales = salesDailyMapper.selectList(Wrappers.<SalesDaily>lambdaQuery()
                .in(SalesDaily::getStoreId, storeIds)
                .ge(SalesDaily::getBizDate, firstSalesDate)
                .lt(SalesDaily::getBizDate, date));
        for (SalesDaily sale : sales) {
            salesByKey.computeIfAbsent(key(sale.getStoreId(), sale.getIngredientId()), k -> new HashMap<>())
                    .put(sale.getBizDate(), sale.getQty());
        }
        Set<String> existingKeys = suggestionMapper.selectList(Wrappers.<Suggestion>lambdaQuery()
                        .select(Suggestion::getStoreId, Suggestion::getIngredientId)
                        .in(Suggestion::getStoreId, storeIds).eq(Suggestion::getSuggestionDate, date))
                .stream().map(s -> key(s.getStoreId(), s.getIngredientId())).collect(Collectors.toSet());

        int generated = 0;
        int skippedExisting = 0;
        int skippedMissingData = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Store store : stores) {
            for (Ingredient ingredient : ingredients) {
                String key = key(store.getId(), ingredient.getId());
                if (existingKeys.contains(key)) {
                    skippedExisting++;
                    continue;
                }
                IngredientSupplyTerm term = terms.get(ingredient.getId());
                Inventory inventory = inventories.get(key);
                if (term == null || inventory == null) {
                    skippedMissingData++;
                    continue;
                }
                Map<LocalDate, BigDecimal> dailySales = salesByKey.getOrDefault(key, Map.of());
                List<BigDecimal> last7 = new ArrayList<>(7);
                for (int daysAgo = 7; daysAgo >= 1; daysAgo--) {
                    last7.add(dailySales.get(date.minusDays(daysAgo)));
                }
                ReplenishmentCalculator.CalculationResult result;
                try {
                    result = calculator.calculate(new ReplenishmentCalculator.CalculationInput(
                            zeroIfNull(inventory.getOnHandQty()), zeroIfNull(inventory.getInTransitQty()),
                            zeroIfNull(inventory.getSafetyStockQty()), term.getBoxSpec(),
                            term.getMoqBoxes() == null ? 0 : term.getMoqBoxes(),
                            term.getLeadTimeDays() == null ? 0 : term.getLeadTimeDays(), last7));
                } catch (IllegalArgumentException ex) {
                    skippedMissingData++;
                    continue;
                }
                Suggestion suggestion = new Suggestion();
                suggestion.setStoreId(store.getId());
                suggestion.setIngredientId(ingredient.getId());
                suggestion.setSuggestionDate(date);
                suggestion.setAverageDailyQty(result.averageDailyQty());
                suggestion.setForecastQty(result.forecastQty());
                suggestion.setOnHandQty(zeroIfNull(inventory.getOnHandQty()));
                suggestion.setInTransitQty(zeroIfNull(inventory.getInTransitQty()));
                suggestion.setSafetyStockQty(zeroIfNull(inventory.getSafetyStockQty()));
                suggestion.setTargetQty(result.targetQty());
                suggestion.setNetRequirement(result.netRequirement());
                suggestion.setLowerQty(result.lowerQty());
                suggestion.setRecommendedQty(result.recommendedQty());
                suggestion.setUpperQty(result.upperQty());
                suggestion.setFinalQty(result.recommendedQty());
                suggestion.setDataDays(result.dataDays());
                suggestion.setLeadTimeDays(term.getLeadTimeDays());
                suggestion.setBoxSpec(term.getBoxSpec());
                suggestion.setMoqBoxes(term.getMoqBoxes());
                suggestion.setUnitPrice(term.getUnitPrice());
                suggestion.setConfidence(result.confidence());
                suggestion.setStatus(SuggestionStatuses.OPEN);
                suggestion.setGeneratedAt(now);
                suggestion.setUpdatedAt(now);
                suggestion.setVersion(0);
                suggestionMapper.insert(suggestion);
                existingKeys.add(key);
                generated++;
            }
        }
        return new ReplenishmentDtos.GenerationResult(date, stores.size(), generated, skippedExisting,
                skippedMissingData);
    }

    public ReplenishmentDtos.DashboardResponse dashboard(AuthUser user) {
        Long scopedStoreId = resolveListStoreId(user, null);
        LambdaQueryWrapper<Store> storeQuery = Wrappers.<Store>lambdaQuery()
                .eq(Store::getIsActive, true).orderByAsc(Store::getId);
        if (scopedStoreId != null) {
            storeQuery.eq(Store::getId, scopedStoreId);
        }
        List<Store> stores = storeMapper.selectList(storeQuery);
        List<Long> storeIds = stores.stream().map(Store::getId).toList();

        LocalDate suggestionDate = resolveDashboardDate(scopedStoreId);
        List<Suggestion> suggestions = storeIds.isEmpty() ? List.of()
                : suggestionMapper.selectList(Wrappers.<Suggestion>lambdaQuery()
                .eq(Suggestion::getSuggestionDate, suggestionDate).in(Suggestion::getStoreId, storeIds));
        Map<Long, Ingredient> ingredientMap = ingredientMapper.selectList(null).stream()
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));
        int activeIngredientCount = (int) ingredientMap.values().stream()
                .filter(ingredient -> Boolean.TRUE.equals(ingredient.getIsActive())).count();
        Map<Long, Integer> lowStockByStore = new HashMap<>();
        if (!storeIds.isEmpty()) {
            for (Inventory inventory : inventoryMapper.selectList(Wrappers.<Inventory>lambdaQuery()
                    .in(Inventory::getStoreId, storeIds))) {
                Ingredient ingredient = ingredientMap.get(inventory.getIngredientId());
                if (ingredient != null && Boolean.TRUE.equals(ingredient.getIsActive())
                        && inventory.getOnHandQty() != null && inventory.getSafetyStockQty() != null
                        && inventory.getOnHandQty().compareTo(inventory.getSafetyStockQty()) < 0) {
                    lowStockByStore.merge(inventory.getStoreId(), 1, Integer::sum);
                }
            }
        }

        Map<Long, List<Suggestion>> suggestionsByStore = suggestions.stream()
                .collect(Collectors.groupingBy(Suggestion::getStoreId));
        List<ReplenishmentDtos.StoreOverview> storeOverviews = stores.stream().map(store -> {
            List<Suggestion> rows = suggestionsByStore.getOrDefault(store.getId(), List.of());
            return new ReplenishmentDtos.StoreOverview(store.getId(), store.getName(), store.getRegion(), rows.size(),
                    countStatus(rows, SuggestionStatuses.OPEN),
                    countStatus(rows, SuggestionStatuses.PENDING_APPROVAL),
                    countStatus(rows, SuggestionStatuses.APPROVED),
                    countStatus(rows, SuggestionStatuses.REJECTED),
                    lowStockByStore.getOrDefault(store.getId(), 0),
                    totalValue(rows, false), totalValue(rows, true));
        }).toList();

        Map<String, List<Suggestion>> suggestionsByCategory = suggestions.stream()
                .collect(Collectors.groupingBy(s -> {
                    Ingredient ingredient = ingredientMap.get(s.getIngredientId());
                    return ingredient == null ? "未分类" : ingredient.getCategory();
                }));
        List<ReplenishmentDtos.CategoryOverview> categoryOverviews = suggestionsByCategory.entrySet().stream()
                .map(entry -> new ReplenishmentDtos.CategoryOverview(entry.getKey(), entry.getValue().size(),
                        countStatus(entry.getValue(), SuggestionStatuses.APPROVED),
                        totalValue(entry.getValue(), false), totalValue(entry.getValue(), true)))
                .sorted(Comparator.comparing(ReplenishmentDtos.CategoryOverview::finalValue).reversed()
                        .thenComparing(ReplenishmentDtos.CategoryOverview::category))
                .toList();
        ReplenishmentDtos.Summary summary = new ReplenishmentDtos.Summary(stores.size(), activeIngredientCount,
                suggestions.size(), countStatus(suggestions, SuggestionStatuses.OPEN),
                countStatus(suggestions, SuggestionStatuses.PENDING_APPROVAL),
                countStatus(suggestions, SuggestionStatuses.APPROVED),
                lowStockByStore.values().stream().mapToInt(Integer::intValue).sum(),
                totalValue(suggestions, false), totalValue(suggestions, true));
        return new ReplenishmentDtos.DashboardResponse(suggestionDate, summary, storeOverviews, categoryOverviews);
    }

    private LocalDate resolveDashboardDate(Long storeId) {
        LambdaQueryWrapper<Suggestion> latest = Wrappers.<Suggestion>lambdaQuery()
                .select(Suggestion::getSuggestionDate).orderByDesc(Suggestion::getSuggestionDate).last("LIMIT 1");
        if (storeId != null) {
            latest.eq(Suggestion::getStoreId, storeId);
        }
        List<Suggestion> rows = suggestionMapper.selectList(latest);
        return rows.isEmpty() || rows.getFirst().getSuggestionDate() == null
                ? LocalDate.now() : rows.getFirst().getSuggestionDate();
    }

    private Long resolveListStoreId(AuthUser user, Long requestedStoreId) {
        if (CurrentUser.hasRole(user, Role.MANAGER)) {
            if (user.storeId() == null) {
                throw BusinessException.forbidden("当前账号未绑定门店，请联系总部管理员");
            }
            if (requestedStoreId != null && !requestedStoreId.equals(user.storeId())) {
                throw BusinessException.forbidden("无权访问其他门店的数据");
            }
            return user.storeId();
        }
        return requestedStoreId;
    }

    private void checkStoreAccess(AuthUser user, Long storeId) {
        if (CurrentUser.hasRole(user, Role.MANAGER) && !Objects.equals(user.storeId(), storeId)) {
            throw BusinessException.forbidden("无权访问其他门店的数据");
        }
    }

    private Suggestion requireSuggestion(Long id) {
        Suggestion suggestion = id == null ? null : suggestionMapper.selectById(id);
        if (suggestion == null) {
            throw BusinessException.notFound("补货建议不存在");
        }
        return suggestion;
    }

    private static String normalizeStatus(String rawStatus, Set<String> allowed) {
        if (!StringUtils.hasText(rawStatus)) {
            return null;
        }
        String status = rawStatus.trim().toUpperCase();
        if (!allowed.contains(status)) {
            throw BusinessException.badRequest("不支持的状态：" + rawStatus);
        }
        return status;
    }

    private List<ReplenishmentDtos.SuggestionView> toViews(List<Suggestion> suggestions) {
        if (suggestions.isEmpty()) {
            return List.of();
        }
        List<Long> storeIds = suggestions.stream().map(Suggestion::getStoreId).distinct().toList();
        List<Long> ingredientIds = suggestions.stream().map(Suggestion::getIngredientId).distinct().toList();
        Map<Long, Store> stores = storeMapper.selectBatchIds(storeIds).stream()
                .collect(Collectors.toMap(Store::getId, Function.identity()));
        Map<Long, Ingredient> ingredients = ingredientMapper.selectBatchIds(ingredientIds).stream()
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));
        Map<Long, IngredientSupplyTerm> terms = termMapper.selectList(Wrappers.<IngredientSupplyTerm>lambdaQuery()
                        .in(IngredientSupplyTerm::getIngredientId, ingredientIds))
                .stream().collect(Collectors.toMap(IngredientSupplyTerm::getIngredientId, Function.identity(),
                        (first, second) -> first));
        List<Long> supplierIds = terms.values().stream().map(IngredientSupplyTerm::getSupplierId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, Supplier> suppliers = supplierIds.isEmpty() ? Map.of()
                : supplierMapper.selectBatchIds(supplierIds).stream()
                .collect(Collectors.toMap(Supplier::getId, Function.identity()));
        return suggestions.stream().map(s -> {
            Store store = stores.get(s.getStoreId());
            Ingredient ingredient = ingredients.get(s.getIngredientId());
            IngredientSupplyTerm term = terms.get(s.getIngredientId());
            Supplier supplier = term == null ? null : suppliers.get(term.getSupplierId());
            return new ReplenishmentDtos.SuggestionView(s.getId(), s.getStoreId(),
                    store == null ? "未知门店" : store.getName(), store == null ? null : store.getCode(),
                    s.getIngredientId(), ingredient == null ? "未知食材" : ingredient.getName(),
                    ingredient == null ? null : ingredient.getSkuCode(),
                    ingredient == null ? "未分类" : ingredient.getCategory(),
                    ingredient == null ? null : ingredient.getUnit(),
                    ingredient == null ? null : ingredient.getStorageType(),
                    supplier == null ? null : supplier.getName(), s.getSuggestionDate(),
                    s.getAverageDailyQty(), s.getForecastQty(), s.getOnHandQty(), s.getInTransitQty(),
                    s.getSafetyStockQty(), s.getTargetQty(), s.getNetRequirement(), s.getLowerQty(),
                    s.getRecommendedQty(), s.getUpperQty(), s.getAdjustedQty(), s.getFinalQty(),
                    s.getDataDays(), s.getLeadTimeDays(), s.getBoxSpec(), s.getMoqBoxes(), s.getUnitPrice(),
                    s.getConfidence(), s.getStatus(), s.getGeneratedAt(), s.getUpdatedAt(), s.getVersion());
        }).toList();
    }

    private List<ReplenishmentDtos.AdjustmentView> toAdjustmentViews(List<SuggestionAdjustment> adjustments) {
        if (adjustments.isEmpty()) {
            return List.of();
        }
        List<Long> suggestionIds = adjustments.stream().map(SuggestionAdjustment::getSuggestionId)
                .distinct().toList();
        Map<Long, Suggestion> suggestions = suggestionMapper.selectBatchIds(suggestionIds).stream()
                .collect(Collectors.toMap(Suggestion::getId, Function.identity()));
        Set<Long> storeIds = new HashSet<>();
        Set<Long> ingredientIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        for (Suggestion suggestion : suggestions.values()) {
            storeIds.add(suggestion.getStoreId());
            ingredientIds.add(suggestion.getIngredientId());
        }
        for (SuggestionAdjustment adjustment : adjustments) {
            if (adjustment.getRequestedBy() != null) {
                userIds.add(adjustment.getRequestedBy());
            }
            if (adjustment.getReviewedBy() != null) {
                userIds.add(adjustment.getReviewedBy());
            }
        }
        Map<Long, Store> stores = storeIds.isEmpty() ? Map.of() : storeMapper.selectBatchIds(storeIds).stream()
                .collect(Collectors.toMap(Store::getId, Function.identity()));
        Map<Long, Ingredient> ingredients = ingredientIds.isEmpty() ? Map.of()
                : ingredientMapper.selectBatchIds(ingredientIds).stream()
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));
        Map<Long, User> users = userIds.isEmpty() ? Map.of() : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return adjustments.stream().map(adjustment -> {
            Suggestion suggestion = suggestions.get(adjustment.getSuggestionId());
            Store store = suggestion == null ? null : stores.get(suggestion.getStoreId());
            Ingredient ingredient = suggestion == null ? null : ingredients.get(suggestion.getIngredientId());
            User requester = users.get(adjustment.getRequestedBy());
            User reviewer = adjustment.getReviewedBy() == null ? null : users.get(adjustment.getReviewedBy());
            return new ReplenishmentDtos.AdjustmentView(adjustment.getId(), adjustment.getSuggestionId(),
                    suggestion == null ? null : suggestion.getStoreId(), store == null ? null : store.getName(),
                    suggestion == null ? null : suggestion.getIngredientId(),
                    ingredient == null ? null : ingredient.getName(),
                    ingredient == null ? null : ingredient.getUnit(),
                    suggestion == null ? null : suggestion.getRecommendedQty(), adjustment.getBeforeQty(),
                    adjustment.getAfterQty(), suggestion == null ? null : suggestion.getFinalQty(),
                    suggestion == null ? null : suggestion.getStatus(), adjustment.getReason(),
                    adjustment.getStatus(), adjustment.getRequestedBy(),
                    requester == null ? null : requester.getDisplayName(),
                    adjustment.getReviewedBy(), reviewer == null ? null : reviewer.getDisplayName(),
                    adjustment.getReviewComment(), adjustment.getCreatedAt(), adjustment.getReviewedAt());
        }).toList();
    }

    private static int countStatus(List<Suggestion> suggestions, String status) {
        return (int) suggestions.stream().filter(suggestion -> status.equals(suggestion.getStatus())).count();
    }

    private static BigDecimal totalValue(List<Suggestion> suggestions, boolean approvedOnly) {
        BigDecimal total = BigDecimal.ZERO;
        for (Suggestion suggestion : suggestions) {
            if (approvedOnly && !SuggestionStatuses.APPROVED.equals(suggestion.getStatus())) {
                continue;
            }
            if (suggestion.getFinalQty() != null && suggestion.getUnitPrice() != null) {
                total = total.add(suggestion.getFinalQty().multiply(suggestion.getUnitPrice()));
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String key(Long storeId, Long ingredientId) {
        return storeId + ":" + ingredientId;
    }
}
