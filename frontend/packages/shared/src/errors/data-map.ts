// 失败响应 data 的类型（api.md 2.5「失败响应 data 键目录」；coding-standards 4.1.1 规则 6）。
// 只有本表中的码会带 data（键为 snake_case）；其他码 data 为 null，页面不读。服务端以后增加的键前端忽略（api.md 1.4）。
import type {
  ApplicationStatus,
  ArchiveVersionStatus,
  CartInvalidReason,
  CartItemState,
  CompleteMethod,
  KnowledgeEntryStatus,
  OrderStatus,
  ProductStatus,
} from '../enums/codes'
import type { DateTime, FieldErrorItem, Money } from '../types/common'

/** 422「按提示修改」的多字段问题（11007、12001、13003、13007）：元素结构与 `errors[]` 相同，同样只按 `field` 回显 `message`。 */
export interface ProblemsData {
  problems: FieldErrorItem[]
}

export interface MinPxData {
  min_px: number
  width: number
  height: number
}

/** 错误码 → 该码失败响应 `data` 的类型。 */
export interface ErrorDataMap {
  10001: { retry_after_seconds: number }
  10006: { locked_until: DateTime; minutes: number }
  10101: { max: number }
  11002: { field: string }
  11005: { max: number }
  11007: ProblemsData
  11409: { status: ApplicationStatus; reviewed_at: DateTime }
  12001: ProblemsData
  12009: { max: number; count: number }
  /** `field` 为 JSON 路径 */
  12010: { field: string }
  12011: { spec_values: string[]; sku_ids: number[] }
  12012: { sku_id: number; current_stock: number }
  12409: { current_status: ProductStatus }
  13001: { archive_version_id: number; version_no: number }
  13003: ProblemsData
  13005: { status: ArchiveVersionStatus }
  13006: { field: string }
  13007: ProblemsData
  13409: { status: ArchiveVersionStatus; reviewed_at: DateTime; reviewer_name: string }
  13411: { status: KnowledgeEntryStatus }
  17003: { max_quantity: number }
  17004: { state: Exclude<CartItemState, 'AVAILABLE'>; invalid_reason: CartInvalidReason | null }
  18003: { available: number }
  18004: { current_price: Money }
  18006: { pending_count: number; limit: number }
  18007: { unconfirmed_sku_ids: number[] }
  18011: {
    problem_items: {
      sku_id: number
      problem: 'LOCKED' | 'OFF_SHELF' | 'STOCK_INSUFFICIENT' | 'PRICE_CHANGED'
      available: number | null
      current_price: Money | null
    }[]
  }
  18413: { complete_method: CompleteMethod }
  19003: {
    items: { order_no: string; status: OrderStatus; problem: 'PAID' | 'CANCELLED' | 'EXPIRED' }[]
  }
  21004: { max_amount: Money }
  21005: { max_qty: number }
  21009: { active_aftersale_no: string }
  22001: { record_nos: string[] }
  22002: { shop_ids: number[] }
  22409: { record_nos: string[] }
  25001: { name: string; range_text: string; min_value: string; max_value: string; unit: string }
  /** 库中当前值 */
  25409: { current_value: string }
  26001: { allowed: string[]; formats: string; kind_name: string }
  26002: { max_size: string; max_mb: number; kind_name: string }
  26003: MinPxData
  26004: MinPxData
  26005: { max_minutes: number; duration_sec: number }
  /** 按请求顺序第一个不满足条件的文件 */
  26007: { file_id: number }
  26009: { suggested_side_px: number; width: number; height: number }
  /** 仅 API-397（test profile）；其他 50000 一律 null */
  50000: { failed_step: string }
}

export type ErrorDataCode = keyof ErrorDataMap

/** 各码 `data` 的键（运行时目录，供渲染与守卫测试使用；与 `ErrorDataMap` 由下方类型断言保持一致）。 */
export const ERROR_DATA_KEYS = {
  10001: ['retry_after_seconds'],
  10006: ['locked_until', 'minutes'],
  10101: ['max'],
  11002: ['field'],
  11005: ['max'],
  11007: ['problems'],
  11409: ['status', 'reviewed_at'],
  12001: ['problems'],
  12009: ['max', 'count'],
  12010: ['field'],
  12011: ['spec_values', 'sku_ids'],
  12012: ['sku_id', 'current_stock'],
  12409: ['current_status'],
  13001: ['archive_version_id', 'version_no'],
  13003: ['problems'],
  13005: ['status'],
  13006: ['field'],
  13007: ['problems'],
  13409: ['status', 'reviewed_at', 'reviewer_name'],
  13411: ['status'],
  17003: ['max_quantity'],
  17004: ['state', 'invalid_reason'],
  18003: ['available'],
  18004: ['current_price'],
  18006: ['pending_count', 'limit'],
  18007: ['unconfirmed_sku_ids'],
  18011: ['problem_items'],
  18413: ['complete_method'],
  19003: ['items'],
  21004: ['max_amount'],
  21005: ['max_qty'],
  21009: ['active_aftersale_no'],
  22001: ['record_nos'],
  22002: ['shop_ids'],
  22409: ['record_nos'],
  25001: ['name', 'range_text', 'min_value', 'max_value', 'unit'],
  25409: ['current_value'],
  26001: ['allowed', 'formats', 'kind_name'],
  26002: ['max_size', 'max_mb', 'kind_name'],
  26003: ['min_px', 'width', 'height'],
  26004: ['min_px', 'width', 'height'],
  26005: ['max_minutes', 'duration_sec'],
  26007: ['file_id'],
  26009: ['suggested_side_px', 'width', 'height'],
  50000: ['failed_step'],
} as const satisfies { [C in ErrorDataCode]: readonly (keyof ErrorDataMap[C])[] }

// 编译期断言：ERROR_DATA_KEYS 与 ErrorDataMap 的码集合相同、每个码的键集合相同（缺键或多键都无法通过类型检查）
type Equals<A, B> = [A] extends [B] ? ([B] extends [A] ? true : false) : false
type KeysMatch = {
  [C in ErrorDataCode]: Equals<(typeof ERROR_DATA_KEYS)[C][number], keyof ErrorDataMap[C]>
}[ErrorDataCode]
type CodesMatch = Equals<keyof typeof ERROR_DATA_KEYS, ErrorDataCode>
type AllMatch = false extends KeysMatch | CodesMatch ? false : true
const dataKeysMatchType: AllMatch = true
void dataKeysMatchType

/** 该码是否在 2.5 中带 `data`。 */
export function hasErrorData(code: number): code is ErrorDataCode {
  return Object.prototype.hasOwnProperty.call(ERROR_DATA_KEYS, code)
}
