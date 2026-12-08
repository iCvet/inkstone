// 错误文案渲染（coding-standards 4.1.1 规则 3、6）：本地同名占位符模板 + data；缺模板或缺键时退回服务端 message。
import { formatDateTime, isDateTimeString } from '../format/datetime'
import { ERROR_CODES, ERROR_MESSAGES, type KnownErrorCode } from './catalog'
import { hasErrorData } from './data-map'

const PLACEHOLDER = /\{([a-z][a-z0-9_]*)\}/g

/** 兜底文案：既没有本地模板也没有服务端文案时使用（50000 的统一文案）。 */
export const FALLBACK_ERROR_MESSAGE = ERROR_MESSAGES[ERROR_CODES.SYSTEM_ERROR]

/** 文案模板；未登记的码为 undefined。 */
export function getErrorTemplate(code: number): string | undefined {
  return Object.prototype.hasOwnProperty.call(ERROR_MESSAGES, code)
    ? ERROR_MESSAGES[code as KnownErrorCode]
    : undefined
}

/** 模板中的占位符名（按出现顺序）。 */
export function templatePlaceholders(template: string): string[] {
  return [...template.matchAll(PLACEHOLDER)].map((m) => m[1]!)
}

/** 占位符取值的展示：时刻按 `YYYY-MM-DD HH:mm:ss`（与后端渲染一致），金额等字符串原样，其余 String()。 */
function renderValue(value: unknown): string {
  if (typeof value === 'string' && isDateTimeString(value)) return formatDateTime(value)
  return String(value)
}

/**
 * 给用户看的错误文案。
 * - 有本地模板且模板的占位符都能从 `data` 取到 → 渲染本地模板；
 * - 模板缺失、或缺少某个占位符的键（含未列入 2.5 的码不读 data）→ 退回 `serverMessage`；
 * - 也没有服务端文案时 → 本地模板原样（占位符保留），再不行用 50000 统一文案。
 */
export function getErrorMessage(
  code: number,
  data: unknown,
  serverMessage?: string | null,
): string {
  const template = getErrorTemplate(code)
  const fallback = serverMessage || template || FALLBACK_ERROR_MESSAGE
  if (template === undefined) return fallback
  const placeholders = templatePlaceholders(template)
  if (placeholders.length === 0) return template
  const values =
    hasErrorData(code) && data !== null && typeof data === 'object'
      ? (data as Record<string, unknown>)
      : {}
  if (!placeholders.every((key) => values[key] !== undefined && values[key] !== null))
    return fallback
  return template.replace(PLACEHOLDER, (_, key: string) => renderValue(values[key]))
}
