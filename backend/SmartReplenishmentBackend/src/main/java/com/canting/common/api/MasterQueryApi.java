package com.canting.common.api;

import com.canting.common.dto.BomDto;
import com.canting.common.dto.CalendarEventDto;
import com.canting.common.dto.SalesDailyDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.StoreDto;
import com.canting.common.dto.UserDto;

import java.time.LocalDate;
import java.util.List;

/**
 * 主数据只读门面（F1 提供，F2–F6 调用；编码规范 §9.4，只增不改）。
 * 实现：com.canting.module.f1.api.MasterQueryApiImpl。
 * 约定：按 ID 查不到返回 null（门面不抛 404）；列表查不到返回空列表，不返回 null。
 * 数据范围（门店授权）由调用方按自己接口的用户上下文校验，门面只按入参读取。
 */
public interface MasterQueryApi {

    /** 门店；不存在返回 null。 */
    StoreDto store(Long storeId);

    /** 全部门店（按 storeId 升序）。 */
    List<StoreDto> stores();

    /** SKU（含单位换算 unitConversions、主供应商名 supplierName、stdCost）；不存在返回 null。 */
    SkuDto sku(Long skuId);

    /**
     * SKU 列表。
     *
     * @param storeId 非空时只返回该门店在售（md_store_assortment 当前有效且在售）的 SKU
     * @param status  非空时按状态过滤（ENABLED / DISABLED）
     */
    List<SkuDto> skus(Long storeId, String status);

    /** 菜品 BOM（菜品 + 全部配方行）；菜品不存在返回 null。 */
    BomDto bom(Long dishId);

    /**
     * 销售日快照（仅 row_status=SUCCESS 的有效记录，按 saleDate、skuId 升序）。
     *
     * @param skuId 可为 null（= 该门店全部 SKU）
     * @param from  可为 null（不设下限）
     * @param to    可为 null（不设上限）
     */
    List<SalesDailyDto> salesDaily(Long storeId, Long skuId, LocalDate from, LocalDate to);

    /** 促销/团餐/节假日日历（按 eventDate、calendarId 升序）；from/to 可为 null。 */
    List<CalendarEventDto> calendar(Long storeId, LocalDate from, LocalDate to);

    /** 某门店某日应售 SKU ID 列表（md_store_assortment：在售且生效区间覆盖 date）。 */
    List<Long> assortment(Long storeId, LocalDate date);

    /** 用户（含可访问门店 storeIds、负责区域 regionIds；不含密码）；不存在返回 null。 */
    UserDto user(Long userId);

    /** 用户列表；role / status 可为 null（不过滤）。 */
    List<UserDto> users(String role, String status);

    /** 全部用户（等价于 users(null, null)）。 */
    default List<UserDto> users() {
        return users(null, null);
    }
}
