import { describe, expect, it } from 'vitest'
import { beijingToday, formatDate, formatDateTime, isDateTimeString, toEpochMs } from './datetime'

describe('北京时间格式化（ux-spec 6.4、api.md 1.6）', () => {
  it('+08:00 时刻显示为 YYYY-MM-DD HH:mm:ss', () => {
    expect(formatDateTime('2026-11-21T14:35:12+08:00')).toBe('2026-11-21 14:35:12')
  })

  it('其他偏移一律换算到北京时间（与浏览器时区无关），跨日正确', () => {
    expect(formatDateTime('2026-11-21T06:35:12Z')).toBe('2026-11-21 14:35:12')
    expect(formatDateTime('2026-12-31T16:00:00Z')).toBe('2027-01-01 00:00:00')
    expect(formatDateTime('2026-11-21T00:00:00-05:00')).toBe('2026-11-21 13:00:00')
  })

  it('接受毫秒时间戳与 Date', () => {
    const ms = Date.parse('2026-11-21T14:35:12+08:00')
    expect(formatDateTime(ms)).toBe('2026-11-21 14:35:12')
    expect(formatDateTime(new Date(ms))).toBe('2026-11-21 14:35:12')
  })

  it('空值为空串；无法识别（含不带偏移的本地时间）原样返回，不按本地时区猜测', () => {
    expect(formatDateTime(null)).toBe('')
    expect(formatDateTime(undefined)).toBe('')
    expect(formatDateTime('')).toBe('')
    expect(formatDateTime('2026-11-21 14:35:12')).toBe('2026-11-21 14:35:12')
    expect(formatDateTime('abc')).toBe('abc')
    expect(Number.isNaN(toEpochMs('2026-11-21T14:35:12'))).toBe(true)
  })

  it('日期：时刻取北京日期，日期字符串原样', () => {
    expect(formatDate('2026-11-21T23:59:59+08:00')).toBe('2026-11-21')
    expect(formatDate('2026-11-21T16:00:00Z')).toBe('2026-11-22')
    expect(formatDate('2026-11-21')).toBe('2026-11-21')
    expect(formatDate(null)).toBe('')
    expect(formatDate('bad')).toBe('bad')
  })

  it('isDateTimeString 只认带偏移的 ISO 8601', () => {
    expect(isDateTimeString('2026-11-21T14:35:12+08:00')).toBe(true)
    expect(isDateTimeString('2026-11-21T14:35:12.123Z')).toBe(true)
    expect(isDateTimeString('2026-11-21')).toBe(false)
    expect(isDateTimeString('6900.00')).toBe(false)
  })

  it('北京时间的「今天」', () => {
    expect(beijingToday(Date.parse('2026-12-07T16:30:00Z'))).toBe('2026-12-08')
  })
})
