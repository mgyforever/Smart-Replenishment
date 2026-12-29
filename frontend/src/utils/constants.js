export const SUGGESTION_STATUS = {
  OPEN: { label: '待确认', tone: 'neutral' },
  PENDING_APPROVAL: { label: '待审批', tone: 'amber' },
  APPROVED: { label: '已确认', tone: 'green' },
  REJECTED: { label: '已驳回', tone: 'red' },
}

export const ADJUSTMENT_STATUS = {
  PENDING: { label: '待审批', tone: 'amber' },
  AUTO_APPROVED: { label: '区间内自动确认', tone: 'green' },
  APPROVED: { label: '总部已批准', tone: 'green' },
  REJECTED: { label: '总部已驳回', tone: 'red' },
}

export const CONFIDENCE = {
  HIGH: { label: '高置信', tone: 'green' },
  MEDIUM: { label: '中置信', tone: 'amber' },
  LOW: { label: '低置信', tone: 'red' },
}

export const STORAGE_TYPES = {
  AMBIENT: { label: '常温', tone: 'amber' },
  CHILLED: { label: '冷藏', tone: 'blue' },
  FROZEN: { label: '冷冻', tone: 'green' },
}

export const ROLE_TONES = {
  ADMIN: 'green',
  SUPERVISOR: 'amber',
  MANAGER: 'terracotta',
}

export const CATEGORY_OPTIONS = ['蔬菜', '肉禽', '米面粮油', '调味品', '乳制品', '冷冻食材']
export const UNIT_OPTIONS = ['千克', '升', '袋', '箱', '个', '份']
