import { describe, expect, it } from 'vitest'
import {
  formatCostAmount,
  formatMoney,
  formatPrice,
  formatRate,
  isValidMoneyInput,
  normalizeMoneyInput,
} from './money'

describe('金额展示（ux-spec 6.5）', () => {
  it('¥ + 千分位 + 2 位小数，¥ 与数字之间不留空格', () => {
    expect(formatMoney('6800.00')).toBe('¥6,800.00')
    expect(formatMoney('0.00')).toBe('¥0.00')
    expect(formatMoney('12000.00')).toBe('¥12,000.00')
    expect(formatMoney('999999.99')).toBe('¥999,999.99')
    expect(formatMoney('1234567890.10')).toBe('¥1,234,567,890.10')
  })

  it('不足 2 位小数补零；多于 2 位按字符串四舍五入（不经浮点）', () => {
    expect(formatMoney('6800')).toBe('¥6,800.00')
    expect(formatMoney('6800.5')).toBe('¥6,800.50')
    expect(formatMoney('0.005')).toBe('¥0.01')
    expect(formatMoney('1.004')).toBe('¥1.00')
    expect(formatMoney('999.995')).toBe('¥1,000.00')
    // 浮点会把 1.005 算成 1.00
    expect(formatMoney('1.005')).toBe('¥1.01')
  })

  it('减项显示为 -¥800.00', () => {
    expect(formatMoney('800.00', { negative: true })).toBe('-¥800.00')
  })

  it('空值为空串，无法识别的值原样返回', () => {
    expect(formatMoney(null)).toBe('')
    expect(formatMoney(undefined)).toBe('')
    expect(formatMoney('')).toBe('')
    expect(formatMoney('-1')).toBe('-1')
    expect(formatMoney('abc')).toBe('abc')
  })

  it('多规格未选规格显示「¥280.00 起」', () => {
    expect(formatPrice('280.00', true)).toBe('¥280.00 起')
    expect(formatPrice('280.00')).toBe('¥280.00')
    expect(formatPrice(null, true)).toBe('')
  })
})

describe('比例与费用', () => {
  it('佣金比例去掉末尾的 0：5% / 5.5% / 5.25%', () => {
    expect(formatRate('5.00')).toBe('5%')
    expect(formatRate('5.50')).toBe('5.5%')
    expect(formatRate('5.25')).toBe('5.25%')
    expect(formatRate('10.00')).toBe('10%')
    expect(formatRate('0.00')).toBe('0%')
    expect(formatRate(null)).toBe('')
    expect(formatRate('x')).toBe('x')
  })

  it('cost_amount（6 位小数）四舍五入到 4 位展示', () => {
    expect(formatCostAmount('0.001280')).toBe('¥0.0013')
    expect(formatCostAmount('0.000049')).toBe('¥0.0000')
    expect(formatCostAmount('12.345650')).toBe('¥12.3457')
    expect(formatCostAmount(null)).toBe('')
    expect(formatCostAmount('bad')).toBe('bad')
  })
})

describe('金额输入（api.md 1.7）', () => {
  it('合法：最多 10 位整数、2 位小数', () => {
    expect(isValidMoneyInput('6800')).toBe(true)
    expect(isValidMoneyInput('6800.5')).toBe(true)
    expect(isValidMoneyInput('0.01')).toBe(true)
    expect(isValidMoneyInput('9999999999.99')).toBe(true)
  })

  it('非法：负号、科学计数法、空串、超过 2 位小数、千分位、¥、超过 10 位整数', () => {
    for (const value of ['-1', '1e3', '', '1.234', '6,800', '¥6800', '12345678901', '1.', '.5']) {
      expect(isValidMoneyInput(value), value).toBe(false)
    }
  })

  it('失焦补足两位小数；不合法原样返回', () => {
    expect(normalizeMoneyInput('6800.5')).toBe('6800.50')
    expect(normalizeMoneyInput('6800')).toBe('6800.00')
    expect(normalizeMoneyInput(' 007.1 ')).toBe('7.10')
    expect(normalizeMoneyInput('1.234')).toBe('1.234')
  })
})
