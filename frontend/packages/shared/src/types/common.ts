// 通用约定的类型（api.md 1.4～1.7）。接口类型字段保持 snake_case，与契约一致，不做命名转换（coding-standards 第 2 节）。

/** 金额：字符串，单位元，固定 2 位小数，如 `"6800.00"`（api.md 1.7）。只用 format/money 展示，不参与浮点运算。 */
export type Money = string

/** 比例：字符串百分数，2 位小数，`"5.00"` 表示 5%（api.md 1.7）。 */
export type Rate = string

/** 时刻：ISO 8601，固定 `+08:00`，精确到秒，如 `"2026-11-21T14:35:12+08:00"`（api.md 1.6）。 */
export type DateTime = string

/** 日期：`YYYY-MM-DD`（api.md 1.6）。 */
export type DateOnly = string

/** 字段级错误（api.md 1.4）：前端只按 `field` 回显 `message`，不依赖 `code` 的取值。 */
export interface FieldErrorItem {
  field: string
  code: string
  message: string
}

/** 统一响应结构（api.md 1.4；成功与失败相同）。`request_id` 为不透明字符串，不解析格式。 */
export interface ApiEnvelope<T = unknown> {
  code: number
  message: string
  data: T
  /** 仅 40001 时出现 */
  errors?: FieldErrorItem[]
  request_id: string
  server_time: DateTime
}

/** 分页请求参数（api.md 1.5）：`page` 从 1 开始，`page_size` 上限 50。 */
export interface PageQuery {
  page?: number
  page_size?: number
}

/** 分页响应（api.md 1.5）：页码超出范围时返回最后一页，`page` 为实际页码。 */
export interface PageResult<T> {
  items: T[]
  total: number
  page: number
  page_size: number
}

/** 带汇总的分页响应（api.md 1.5：`summary` 与 `items` 使用同一筛选条件）。 */
export interface SummarizedPageResult<T, S> extends PageResult<T> {
  summary: S
}

/** 游标分页响应（api.md 1.5，消息流）：取更早的消息带 `has_more_before`，补拉更新的消息带 `has_more_after`。 */
export interface CursorPage<T> {
  items: T[]
  has_more_before?: boolean
  has_more_after?: boolean
}

/** 店铺对象（api.md 1.4）：`logo_url` 按需返回。 */
export interface ShopBrief {
  shop_id: number
  shop_name: string
  logo_url?: string | null
}
