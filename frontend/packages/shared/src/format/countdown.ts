// 基于 server_time 的倒计时（ux-spec 6.4、api.md 1.4 / 1.6、NFR-018）：页面不依赖本地时钟。
import type { DateTime } from '../types/common'
import { toEpochMs } from './datetime'

const SECOND = 1000
const MINUTE = 60 * SECOND
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

/** 支付剩余 ≤ 5 分钟强调显示（ux-spec 6.4）。 */
export const PAY_URGENT_THRESHOLD_MS = 5 * MINUTE

/** 服务器时钟：每次收到响应时用 `server_time` 校准，`now()` 给出估算的服务器当前时刻。 */
export interface ServerClock {
  /** 用响应中的 `server_time` 校准；`receivedAt` 为收到响应时的本地时刻（缺省取当前）。无法识别的时间忽略。 */
  sync(serverTime: DateTime, receivedAt?: number): void
  /** 估算的服务器当前时刻（毫秒）；尚未校准时等于本地时刻。 */
  now(): number
  /** 服务器时间 - 本地时间（毫秒）。 */
  readonly offsetMs: number
  readonly isSynced: boolean
}

export function createServerClock(localNow: () => number = () => Date.now()): ServerClock {
  let offset = 0
  let synced = false
  return {
    sync(serverTime, receivedAt = localNow()) {
      const serverMs = toEpochMs(serverTime)
      if (Number.isNaN(serverMs)) return
      offset = serverMs - receivedAt
      synced = true
    },
    now: () => localNow() + offset,
    get offsetMs() {
      return offset
    },
    get isSynced() {
      return synced
    },
  }
}

/** 距截止时刻的剩余毫秒（已到期为 0；截止时刻无法解析时按已到期返回 0，不显示 NaN）。 */
export function remainingMs(deadline: DateTime, nowMs: number): number {
  const deadlineMs = toEpochMs(deadline)
  if (Number.isNaN(deadlineMs)) return 0
  return Math.max(0, deadlineMs - nowMs)
}

/** 截止时刻起（含）按已到期处理（api.md 1.6、NFR-018）；截止时刻无法解析时也按已到期处理。 */
export function isDeadlineReached(deadline: DateTime, nowMs: number): boolean {
  const deadlineMs = toEpochMs(deadline)
  return Number.isNaN(deadlineMs) || nowMs >= deadlineMs
}

const pad2 = (n: number) => String(n).padStart(2, '0')

/** 秒级倒计时的「MM 分 SS 秒」：剩余不足 1 秒也显示 1 秒，到期才显示 00 秒。 */
function minutesSeconds(totalSeconds: number): string {
  return `${pad2(Math.floor(totalSeconds / 60) % 60)} 分 ${pad2(totalSeconds % 60)} 秒`
}

/** 支付剩余时间：不足 1 小时「MM 分 SS 秒」，≥ 1 小时「H 小时 MM 分 SS 秒」（ux-spec 6.4）。 */
export function formatPayCountdown(ms: number): string {
  const totalSeconds = Math.ceil(Math.max(0, ms) / SECOND)
  const hours = Math.floor(totalSeconds / 3600)
  return hours > 0 ? `${hours} 小时 ${minutesSeconds(totalSeconds)}` : minutesSeconds(totalSeconds)
}

/**
 * 自动确认收货（ux-spec 6.4 V1.3）：各位向下取整、不补零、不显示秒；
 * ≥ 1 天「X 天 X 小时后…」，≥ 1 小时「X 小时 X 分后…」，≥ 1 分钟「X 分钟后…」，否则「即将自动确认收货」。截止时刻由页面另行附上。
 */
export function formatAutoConfirmCountdown(ms: number): string {
  if (ms >= DAY)
    return `${Math.floor(ms / DAY)} 天 ${Math.floor((ms % DAY) / HOUR)} 小时后自动确认收货`
  if (ms >= HOUR)
    return `${Math.floor(ms / HOUR)} 小时 ${Math.floor((ms % HOUR) / MINUTE)} 分后自动确认收货`
  if (ms >= MINUTE) return `${Math.floor(ms / MINUTE)} 分钟后自动确认收货`
  return '即将自动确认收货'
}

/** 售后类截止（买家售后期、商家处理、寄回、商家收货）：≥ 1 天「X 天 X 小时」，< 1 天「X 小时 X 分」，< 1 小时「MM 分 SS 秒」。 */
export function formatAftersaleCountdown(ms: number): string {
  const value = Math.max(0, ms)
  if (value >= DAY) return `${Math.floor(value / DAY)} 天 ${Math.floor((value % DAY) / HOUR)} 小时`
  if (value >= HOUR)
    return `${Math.floor(value / HOUR)} 小时 ${Math.floor((value % HOUR) / MINUTE)} 分`
  return minutesSeconds(Math.ceil(value / SECOND))
}
