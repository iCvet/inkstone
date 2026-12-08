// 金额与比例展示（ux-spec 6.5、api.md 1.7、NFR-015）：只做字符串运算，不经过浮点数。
import type { Money, Rate } from '../types/common'

const DECIMAL = /^(\d+)(?:\.(\d+))?$/
/** 请求金额格式（api.md 1.7）：最多 10 位整数、2 位小数。 */
const MONEY_INPUT = /^\d{1,10}(\.\d{1,2})?$/

/** 十进制字符串按 `digits` 位小数四舍五入（半数进位），返回 [整数部分, 小数部分]。 */
function roundDecimal(intPart: string, fracPart: string, digits: number): [string, string] {
  if (fracPart.length <= digits) return [BigInt(intPart).toString(), fracPart.padEnd(digits, '0')]
  const kept = BigInt(intPart + fracPart.slice(0, digits)) + (fracPart[digits]! >= '5' ? 1n : 0n)
  const text = kept.toString().padStart(digits + 1, '0')
  return [text.slice(0, text.length - digits), text.slice(text.length - digits)]
}

const thousands = (intPart: string) => intPart.replace(/\B(?=(\d{3})+(?!\d))/g, ',')

function formatDecimal(value: string, digits: number): string | null {
  const m = DECIMAL.exec(value.trim())
  if (!m) return null
  const [intPart, fracPart] = roundDecimal(m[1]!, m[2] ?? '', digits)
  return `${thousands(intPart)}.${fracPart}`
}

export interface FormatMoneyOptions {
  /** 减项（退款、冲减）显示为 `-¥800.00` */
  negative?: boolean
}

/** `¥` + 千分位 + 2 位小数（`¥6,800.00`）；空值为 `""`，无法识别的值原样返回。 */
export function formatMoney(
  amount: Money | null | undefined,
  options: FormatMoneyOptions = {},
): string {
  if (amount === null || amount === undefined || amount === '') return ''
  const text = formatDecimal(amount, 2)
  if (text === null) return String(amount)
  return `${options.negative ? '-' : ''}¥${text}`
}

/** 商品价格：多规格未选规格时显示「¥280.00 起」（catalog `is_price_from`）。 */
export function formatPrice(price: Money | null | undefined, isPriceFrom = false): string {
  const text = formatMoney(price)
  return text && isPriceFrom ? `${text} 起` : text
}

/** 比例 `"5.00"` → `5%`、`"5.50"` → `5.5%`、`"5.25"` → `5.25%`（去掉末尾的 0，ux-spec 6.5）。 */
export function formatRate(rate: Rate | null | undefined): string {
  if (rate === null || rate === undefined || rate === '') return ''
  const m = DECIMAL.exec(rate.trim())
  if (!m) return String(rate)
  const frac = (m[2] ?? '').replace(/0+$/, '')
  return `${BigInt(m[1]!).toString()}${frac ? `.${frac}` : ''}%`
}

/** 导购费用 `cost_amount`（6 位小数，api.md 1.7 例外）：四舍五入到 4 位展示，不参与金额计算。 */
export function formatCostAmount(amount: string | null | undefined): string {
  if (amount === null || amount === undefined || amount === '') return ''
  const text = formatDecimal(amount, 4)
  return text === null ? String(amount) : `¥${text}`
}

/** 金额输入是否合法（api.md 1.7：数字、最多 10 位整数与 2 位小数，不含 ¥、千分位、负号）。 */
export function isValidMoneyInput(value: string): boolean {
  return MONEY_INPUT.test(value)
}

/** 金额输入失焦后补足两位小数（`"6800.5"` → `"6800.50"`）；不合法时原样返回，由校验提示。 */
export function normalizeMoneyInput(value: string): string {
  const trimmed = value.trim()
  if (!isValidMoneyInput(trimmed)) return value
  const [intPart, fracPart = ''] = trimmed.split('.')
  return `${BigInt(intPart!).toString()}.${fracPart.padEnd(2, '0')}`
}
