package com.canting.common.api;

import com.canting.common.dto.InTransitDto;
import com.canting.common.dto.OrderLineDto;
import com.canting.common.dto.OrderSummaryDto;
import com.canting.common.dto.ReceiptResultCmd;
import com.canting.common.dto.ReceiptResultDto;

import java.time.LocalDate;
import java.util.List;

/**
 * 订货单门面（F3 提供，F2、F4、F5、F6 调用；编码规范 §9.4，只增不改）。
 * 实现：com.canting.module.f3.api.OrderQueryApiImpl（F3 宋懿达）。
 * 唯一写命令：applyReceiptResult（按 receiptNo 幂等）。
 */
public interface OrderQueryApi {

    /** 订货单明细行；订单不存在返回空列表。 */
    List<OrderLineDto> orderLines(Long orderId);

    /**
     * 在途量：已提交/已批准、未全部收货的订货量（只扣一次，F2 算 QD 时用）；无在途返回 qty=0。
     */
    InTransitDto inTransit(Long storeId, Long skuId);

    /** 区间订货汇总（按订单数 / 订货金额）；无数据返回全 0 对象。 */
    OrderSummaryDto summary(Long storeId, LocalDate from, LocalDate to);

    /**
     * 收货结果回写（F4 调用）：按 receiptNo 幂等（重复请求返回上次结果 duplicate=true）；同一单号内容冲突抛
     * BizException(ErrorCode.CONFLICT)；回写 od_order_line.received_qty 并推进 PARTIALLY_RECEIVED / RECEIVED。
     */
    ReceiptResultDto applyReceiptResult(ReceiptResultCmd cmd);
}
