// 收货地址与行政区划（api/account.md 4.1、4.2）
import type { DateTime } from './common'

/** 收货地址（account.md 4.1）：本人场景完整返回。 */
export interface Address {
  address_id: number
  receiver_name: string
  receiver_phone: string
  province_code: string
  province_name: string
  city_code: string
  city_name: string
  district_code: string
  district_name: string
  detail: string
  is_default: boolean
  updated_at: DateTime
}

/** 行政区划节点（account.md 4.2）。 */
export interface Region {
  /** 6 位行政区划编码 */
  code: string
  name: string
  /** 1 省级、2 地级、3 县级 */
  region_level: 1 | 2 | 3
  has_children: boolean
}
