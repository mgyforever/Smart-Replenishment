package com.chainfresh.replenish.suggestion;

import java.util.Set;

/**
 * 建议与调整的状态常量。建议状态跟随最近一次调整变更。
 */
public final class SuggestionStatuses {

    public static final String OPEN = "OPEN";
    public static final String APPROVED = "APPROVED";
    public static final String PENDING_APPROVAL = "PENDING_APPROVAL";
    public static final String REJECTED = "REJECTED";

    public static final String ADJ_AUTO_APPROVED = "AUTO_APPROVED";
    public static final String ADJ_PENDING = "PENDING";
    public static final String ADJ_APPROVED = "APPROVED";
    public static final String ADJ_REJECTED = "REJECTED";

    public static final String CONFIDENCE_HIGH = "HIGH";
    public static final String CONFIDENCE_MEDIUM = "MEDIUM";
    public static final String CONFIDENCE_LOW = "LOW";

    public static final Set<String> SUGGESTION_STATUSES =
            Set.of(OPEN, APPROVED, PENDING_APPROVAL, REJECTED);
    public static final Set<String> ADJUSTMENT_STATUSES =
            Set.of(ADJ_AUTO_APPROVED, ADJ_PENDING, ADJ_APPROVED, ADJ_REJECTED);

    private SuggestionStatuses() {
    }
}
