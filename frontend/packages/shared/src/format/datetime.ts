// 北京时间格式化（NFR-018、ux-spec 6.4、api.md 1.6）：结果与浏览器所在时区无关，一律按 UTC+8 显示。
import type { DateTime } from '../types/common'

const BEIJING_OFFSET_MS = 8 * 60 * 60 * 1000
const ISO_DATE_TIME = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:Z|[+-]\d{2}:\d{2})$/
const DATE_ONLY = /^\d{4}-\d{2}-\d{2}$/

export type TimeInput = DateTime | number | Date

/** 是否为带时区偏移的 ISO 8601 时刻字符串（接口中的时刻字段）。 */
export function isDateTimeString(value: string): boolean {
  return ISO_DATE_TIME.test(value)
}

/** 时刻 → 毫秒时间戳；无法识别时为 NaN。字符串只接受带偏移的 ISO 8601（不按本地时区猜测）。 */
export function toEpochMs(value: TimeInput): number {
  if (typeof value === 'number') return value
  if (value instanceof Date) return value.getTime()
  return isDateTimeString(value) ? Date.parse(value) : Number.NaN
}

const pad = (n: number, width = 2) => String(n).padStart(width, '0')

function beijingParts(ms: number) {
  const d = new Date(ms + BEIJING_OFFSET_MS)
  return {
    date: `${pad(d.getUTCFullYear(), 4)}-${pad(d.getUTCMonth() + 1)}-${pad(d.getUTCDate())}`,
    time: `${pad(d.getUTCHours())}:${pad(d.getUTCMinutes())}:${pad(d.getUTCSeconds())}`,
  }
}

/** `YYYY-MM-DD HH:mm:ss`（北京时间）；空值为 `""`，无法识别的字符串原样返回（不吞掉数据）。 */
export function formatDateTime(value: TimeInput | null | undefined): string {
  if (value === null || value === undefined || value === '') return ''
  const ms = toEpochMs(value)
  if (Number.isNaN(ms)) return String(value)
  const { date, time } = beijingParts(ms)
  return `${date} ${time}`
}

/** `YYYY-MM-DD`（北京时间）；已是日期字符串时原样返回。 */
export function formatDate(value: TimeInput | null | undefined): string {
  if (value === null || value === undefined || value === '') return ''
  if (typeof value === 'string' && DATE_ONLY.test(value)) return value
  const ms = toEpochMs(value)
  if (Number.isNaN(ms)) return String(value)
  return beijingParts(ms).date
}

/** 北京时间的「今天」（`YYYY-MM-DD`），用于日期筛选默认值与「不晚于今天」的校验；`nowMs` 应取服务器时间。 */
export function beijingToday(nowMs: number): string {
  return beijingParts(nowMs).date
}
