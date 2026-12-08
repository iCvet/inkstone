// 按 Unicode 码点计长（NFR-017、api.md 1.9）：扩展区汉字（如 𠮷、𪚥）算 1 个字，与后端校验一致。
// 浏览器 maxlength 与 Element Plus 的字数统计按 UTF-16 码元计，扩展区汉字会算 2 个；输入组件用本文件的函数限制与计数。

export interface CodePointOptions {
  /** 先去除首尾空白再计数（服务端校验口径，api.md 1.9） */
  trim?: boolean
}

/** 码点数。 */
export function codePointLength(
  value: string | null | undefined,
  options: CodePointOptions = {},
): number {
  if (!value) return 0
  const text = options.trim ? value.trim() : value
  return Array.from(text).length
}

/** 截断到最多 `max` 个码点，不会把代理对拆开（输入框「最多只能输入 N 字」）。 */
export function truncateToCodePoints(value: string, max: number): string {
  if (max <= 0) return ''
  let count = 0
  let end = 0
  for (const ch of value) {
    if (count === max) return value.slice(0, end)
    count++
    end += ch.length
  }
  return value
}

/** 长度是否在 [min, max] 内（按去除首尾空白后的码点数）。 */
export function isCodePointLengthWithin(
  value: string | null | undefined,
  min: number,
  max: number,
): boolean {
  const length = codePointLength(value, { trim: true })
  return length >= min && length <= max
}

/** 输入框右下角计数「n / 上限」（ux-spec 6.14）。 */
export function formatCountHint(value: string | null | undefined, max: number): string {
  return `${codePointLength(value)} / ${max}`
}
