import { describe, expect, it } from 'vitest'
import {
  createServerClock,
  formatAftersaleCountdown,
  formatAutoConfirmCountdown,
  formatPayCountdown,
  isDeadlineReached,
  PAY_URGENT_THRESHOLD_MS,
  remainingMs,
} from './countdown'

const S = 1000
const M = 60 * S
const H = 60 * M
const D = 24 * H

describe('服务器时钟：倒计时基于 server_time，不依赖本地时钟', () => {
  it('校准后 now() = 本地时刻 + 偏移', () => {
    let local = Date.parse('2026-11-21T14:00:00+08:00') // 本地时钟慢 35 分 12 秒
    const clock = createServerClock(() => local)
    expect(clock.isSynced).toBe(false)
    expect(clock.now()).toBe(local)

    clock.sync('2026-11-21T14:35:12+08:00')
    expect(clock.isSynced).toBe(true)
    expect(clock.offsetMs).toBe(35 * M + 12 * S)
    expect(clock.now()).toBe(Date.parse('2026-11-21T14:35:12+08:00'))

    local += 10 * S
    expect(clock.now()).toBe(Date.parse('2026-11-21T14:35:22+08:00'))
  })

  it('可指定收到响应时的本地时刻；无法识别的 server_time 忽略', () => {
    const clock = createServerClock(() => 5000)
    clock.sync('1970-01-01T00:00:10Z', 4000)
    expect(clock.offsetMs).toBe(6000)
    clock.sync('not-a-time')
    expect(clock.offsetMs).toBe(6000)
  })

  it('缺省使用 Date.now', () => {
    const clock = createServerClock()
    expect(Math.abs(clock.now() - Date.now())).toBeLessThan(1000)
  })
})

describe('截止时刻判定（NFR-018：截止时刻起含当刻按到期处理）', () => {
  const deadline = '2026-11-21T15:05:12+08:00'
  const deadlineMs = Date.parse(deadline)

  it('截止前 1 秒有效，截止当刻起到期', () => {
    expect(isDeadlineReached(deadline, deadlineMs - S)).toBe(false)
    expect(isDeadlineReached(deadline, deadlineMs)).toBe(true)
    expect(isDeadlineReached(deadline, deadlineMs + S)).toBe(true)
  })

  it('剩余时间不为负', () => {
    expect(remainingMs(deadline, deadlineMs - 90 * S)).toBe(90 * S)
    expect(remainingMs(deadline, deadlineMs + S)).toBe(0)
  })

  it('截止时刻无法解析时按已到期处理，倒计时显示 00 而不是 NaN', () => {
    expect(remainingMs('not-a-time', deadlineMs)).toBe(0)
    expect(isDeadlineReached('not-a-time', deadlineMs)).toBe(true)
    expect(formatPayCountdown(remainingMs('not-a-time', deadlineMs))).not.toContain('NaN')
  })
})

describe('支付剩余时间（PG-012 / PG-020 / PG-021）', () => {
  it('不足 1 小时「MM 分 SS 秒」', () => {
    expect(formatPayCountdown(29 * M + 59 * S)).toBe('29 分 59 秒')
    expect(formatPayCountdown(5 * M + 3 * S)).toBe('05 分 03 秒')
    expect(formatPayCountdown(30 * M)).toBe('30 分 00 秒')
  })

  it('≥ 1 小时「H 小时 MM 分 SS 秒」', () => {
    expect(formatPayCountdown(H + 5 * M + 3 * S)).toBe('1 小时 05 分 03 秒')
    expect(formatPayCountdown(H)).toBe('1 小时 00 分 00 秒')
  })

  it('不足 1 秒仍显示 01 秒，到期为 00 分 00 秒', () => {
    expect(formatPayCountdown(1)).toBe('00 分 01 秒')
    expect(formatPayCountdown(0)).toBe('00 分 00 秒')
    expect(formatPayCountdown(-5 * S)).toBe('00 分 00 秒')
  })

  it('≤ 5 分钟强调显示的阈值', () => {
    expect(PAY_URGENT_THRESHOLD_MS).toBe(5 * M)
  })
})

describe('自动确认收货（ux-spec 6.4 V1.3：向下取整、不补零、不显示秒）', () => {
  it('≥ 1 天', () => {
    expect(formatAutoConfirmCountdown(9 * D + 23 * H + 59 * M)).toBe('9 天 23 小时后自动确认收货')
    expect(formatAutoConfirmCountdown(D)).toBe('1 天 0 小时后自动确认收货')
  })

  it('≥ 1 小时且 < 1 天', () => {
    expect(formatAutoConfirmCountdown(5 * H + 12 * M + 59 * S)).toBe('5 小时 12 分后自动确认收货')
  })

  it('≥ 1 分钟且 < 1 小时', () => {
    expect(formatAutoConfirmCountdown(25 * M + 59 * S)).toBe('25 分钟后自动确认收货')
    expect(formatAutoConfirmCountdown(M)).toBe('1 分钟后自动确认收货')
  })

  it('< 1 分钟及截止已到：「即将自动确认收货」', () => {
    expect(formatAutoConfirmCountdown(59 * S)).toBe('即将自动确认收货')
    expect(formatAutoConfirmCountdown(0)).toBe('即将自动确认收货')
  })
})

describe('售后类截止', () => {
  it('≥ 1 天「X 天 X 小时」', () => {
    expect(formatAftersaleCountdown(2 * D + 3 * H + 59 * M)).toBe('2 天 3 小时')
  })

  it('< 1 天「X 小时 X 分」', () => {
    expect(formatAftersaleCountdown(11 * H + 20 * M + 30 * S)).toBe('11 小时 20 分')
  })

  it('< 1 小时「MM 分 SS 秒」，已到期为 00 分 00 秒', () => {
    expect(formatAftersaleCountdown(9 * M + 5 * S)).toBe('09 分 05 秒')
    expect(formatAftersaleCountdown(-1)).toBe('00 分 00 秒')
  })
})
