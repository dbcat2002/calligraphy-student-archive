// ── 阶段 ──
export const STAGE_TRAINING = 'training_camp'
export const STAGE_COMPANION = 'companion_camp'
export const STAGE_MEMBER = 'member_service'

export const STAGES = [STAGE_TRAINING, STAGE_COMPANION, STAGE_MEMBER] as const

export const STAGE_LABELS: Record<string, string> = {
  training_camp: '训练营',
  companion_camp: '陪伴营',
  member_service: '会员服务',
}

export const STAGE_TAG_TYPE: Record<string, string> = {
  training_camp: '',
  companion_camp: 'success',
  member_service: 'warning',
}

export const STAGE_OPTIONS = STAGES.map(v => ({ value: v, label: STAGE_LABELS[v] }))

// ── 产品类型 ──
export const PRODUCT_980 = '980套餐'
export const PRODUCT_3980 = '3980套餐'

export const PRODUCT_OPTIONS = [
  { value: PRODUCT_980, label: '980 套餐' },
  { value: PRODUCT_3980, label: '3980 套餐' },
]

export const PRODUCT_AMOUNT: Record<string, number> = {
  [PRODUCT_980]: 980,
  [PRODUCT_3980]: 3980,
}

// ── 成交状态 ──
export const DEAL_NONE = 'none'
export const DEAL_980 = 'deal_980'
export const DEAL_3980 = 'deal_3980'
export const DEAL_REPEAT = 'repeat'

export const DEAL_LABELS: Record<string, string> = {
  none: '未成交',
  deal_980: '980 成交',
  deal_3980: '3980 成交',
  repeat: '复购',
}

export const DEAL_OPTIONS = Object.entries(DEAL_LABELS).map(([value, label]) => ({ value, label }))

// ── 团队类型样式 ──
export const TEAM_TYPE_STYLE: Record<string, { icon: string; color: string; bgColor?: string; borderColor?: string }> = {
  training_camp: { icon: '🏕️', color: '#6366f1', bgColor: '#eef2ff', borderColor: 'var(--primary-300, #a5b4fc)' },
  companion_camp: { icon: '🌿', color: '#10b981', bgColor: '#d1fae5', borderColor: 'var(--success, #10b981)' },
  member_service: { icon: '💎', color: '#f59e0b', bgColor: '#fef3c7', borderColor: 'var(--warning, #f59e0b)' },
}
