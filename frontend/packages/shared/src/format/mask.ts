// 手机号与地址的展示辅助（NFR-008、ux-spec 6.7、api.md 1.13）。
// 脱敏由服务端按端与场景完成，页面显示服务端返回的值；本文件只负责拼装展示文字，以及本地已有完整号码时的兜底遮蔽。
import type { ReceiverInfo } from '../types/trade'

const PHONE = /^\d{11}$/

/** 前 3 位 + `****` + 后 4 位（`138****0001`）；已脱敏的值原样返回，其他格式整体遮蔽为 `****`。 */
export function maskPhone(phone: string | null | undefined): string {
  if (!phone) return ''
  if (phone.includes('*')) return phone
  return PHONE.test(phone) ? `${phone.slice(0, 3)}****${phone.slice(7)}` : '****'
}

export interface RegionNames {
  province_name: string
  city_name: string
  district_name: string
}

/** 只到区县的地址：「广东省 肇庆市 端州区」（ux-spec 6.7）。 */
export function formatRegion(region: RegionNames): string {
  return [region.province_name, region.city_name, region.district_name].filter(Boolean).join(' ')
}

/** 完整地址：省 市 区县 + 详细地址；没有详细地址（脱敏视图）时只到区县。 */
export function formatAddress(address: RegionNames & { detail?: string | null }): string {
  const region = formatRegion(address)
  return address.detail ? `${region} ${address.detail}` : region
}

/** 收货信息中的手机号：完整视图显示完整号码，脱敏视图显示 `receiver_phone_masked`。 */
export function receiverPhoneText(
  receiver: Pick<ReceiverInfo, 'receiver_phone' | 'receiver_phone_masked'>,
): string {
  return receiver.receiver_phone ?? receiver.receiver_phone_masked
}
