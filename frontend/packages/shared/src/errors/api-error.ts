// 失败响应在前端的统一表示（coding-standards 4.1.1 规则 6）：请求封装把非 0 的 code 抛成 ApiError。
import type { FieldErrorItem } from '../types/common'
import { ERROR_CODES } from './catalog'
import type { ErrorDataCode, ErrorDataMap } from './data-map'
import { hasErrorData } from './data-map'
import { getErrorMessage } from './message'

/** 已知带 data 的码取 2.5 的类型，其余码 data 不读（unknown）。 */
export type ErrorDataOf<C extends number> = C extends ErrorDataCode
  ? ErrorDataMap[C] | null
  : unknown

export interface ApiErrorInit {
  code: number
  message: string
  data?: unknown
  errors?: FieldErrorItem[] | null
  request_id?: string | null
  /** HTTP 状态；请求未到达服务端时为 0 */
  http_status?: number
  /** 请求未到达服务端或响应不是统一结构（断网、代理不可达）时为 true */
  is_network_error?: boolean
}

export class ApiError<C extends number = number> extends Error {
  readonly code: C
  /** 服务端统一文案（已按 data 填充参数） */
  readonly serverMessage: string
  /** 仅 2.5 中的码会带；其他码为 null 或不读 */
  readonly data: ErrorDataOf<C>
  /** 仅 40001：字段级错误，只按 field 回显 message（不依赖 errors[].code） */
  readonly errors: FieldErrorItem[]
  /** 请求 ID：不透明字符串，原样展示 / 上报，不解析格式 */
  readonly request_id: string | null
  readonly http_status: number
  readonly is_network_error: boolean

  constructor(init: ApiErrorInit) {
    super(init.message)
    this.name = 'ApiError'
    this.code = init.code as C
    this.serverMessage = init.message
    // 未列入 2.5 的码不读 data（api.md 1.4）
    this.data = (hasErrorData(init.code) ? (init.data ?? null) : null) as ErrorDataOf<C>
    this.errors = init.errors ?? []
    this.request_id = init.request_id ?? null
    this.http_status = init.http_status ?? 0
    this.is_network_error = init.is_network_error ?? false
  }

  /** 给用户看的文案：按码用本地模板与 data 渲染，缺模板或缺键时用服务端文案。 */
  get displayMessage(): string {
    return getErrorMessage(this.code, this.data, this.serverMessage)
  }

  /** 是否为未登录 / 登录已过期（40101 / 40102；买家端弹登录框，后台跳登录页）。 */
  get isAuthError(): boolean {
    return this.code === ERROR_CODES.UNAUTHENTICATED || this.code === ERROR_CODES.SESSION_EXPIRED
  }
}

/** 按码收窄类型：`if (isApiError(err, 18413) && err.data?.complete_method === 'AUTO_CONFIRMED')`。 */
export function isApiError(error: unknown): error is ApiError
export function isApiError<C extends number>(error: unknown, code: C): error is ApiError<C>
export function isApiError(error: unknown, code?: number): boolean {
  return error instanceof ApiError && (code === undefined || error.code === code)
}

/**
 * 字段 → 提示文案（40001 的 `errors[]` 或 422 的 `data.problems`）：同一字段多条时取第一条。
 * 只回显服务端 `message`，不做字段级错误码 → 文案的映射（api.md 1.4）。
 */
export function fieldErrorMessages(
  items: readonly FieldErrorItem[] | null | undefined,
): Record<string, string> {
  const result: Record<string, string> = {}
  for (const item of items ?? []) {
    if (!Object.hasOwn(result, item.field)) result[item.field] = item.message
  }
  return result
}

/** ApiError 中的全部字段级问题：40001 取 `errors`，带 `problems` 的 422 取 `data.problems`。 */
export function fieldErrorsOf(error: ApiError): Record<string, string> {
  if (error.errors.length > 0) return fieldErrorMessages(error.errors)
  const data = error.data as { problems?: FieldErrorItem[] } | null | undefined
  return fieldErrorMessages(data?.problems)
}
