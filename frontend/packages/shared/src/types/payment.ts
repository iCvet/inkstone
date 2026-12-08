// 支付信息、异常款项退回、退款记录（api/payment.md 第 4 节）。标「视图」的字段按 trade.md 1.2.2 取舍，故为可选。
import type {
  PayChannel,
  RefundInitiatorType,
  RefundStatus,
  ReturnBackReason,
  ReturnBackStatus,
} from '../enums/codes'
import type { DateTime, Money } from './common'

/** 支付信息（payment.md 4.1，订单详情 `payment`）。 */
export interface PaymentBrief {
  channel: PayChannel
  paid_at: DateTime
  /** 商家、运营视图 */
  pay_no?: string
  /** 运营视图 */
  channel_trade_no?: string
}

/** 异常款项退回（payment.md 4.2，订单详情 `return_backs[]`）。 */
export interface ReturnBackBrief {
  reason: ReturnBackReason
  amount: Money
  /** 买家端不区分退回中与退回失败：只有 `RETURNING` / `RETURNED` */
  buyer_status: Extract<ReturnBackStatus, 'RETURNING' | 'RETURNED'>
  channel: PayChannel
  returned_at: DateTime | null
  /** 运营视图 */
  return_no?: string
  /** 运营视图 */
  status?: ReturnBackStatus
  /** 运营视图 */
  pay_no?: string
}

/** 退款记录（payment.md 4.3）：每次发起一条。 */
export interface RefundRecord {
  amount: Money
  channel: PayChannel
  status: RefundStatus
  requested_at: DateTime
  completed_at: DateTime | null
  channel_refund_no: string
  /** 商家、运营视图 */
  initiator_type?: RefundInitiatorType
  /** 运营视图 */
  failure_reason?: string | null
}
