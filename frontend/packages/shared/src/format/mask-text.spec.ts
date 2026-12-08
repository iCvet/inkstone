import { describe, expect, it } from 'vitest'
import { formatAddress, formatRegion, maskPhone, receiverPhoneText } from './mask'
import {
  codePointLength,
  formatCountHint,
  isCodePointLengthWithin,
  truncateToCodePoints,
} from './text'

describe('脱敏展示（NFR-008、ux-spec 6.7）', () => {
  it('手机号前 3 + **** + 后 4', () => {
    expect(maskPhone('13800000001')).toBe('138****0001')
  })

  it('已脱敏原样返回；空值为空串；非 11 位整体遮蔽', () => {
    expect(maskPhone('138****0001')).toBe('138****0001')
    expect(maskPhone(null)).toBe('')
    expect(maskPhone('')).toBe('')
    expect(maskPhone('12345')).toBe('****')
  })

  const receiver = {
    province_name: '广东省',
    city_name: '肇庆市',
    district_name: '端州区',
  }

  it('地址只到区县：「广东省 肇庆市 端州区」', () => {
    expect(formatRegion(receiver)).toBe('广东省 肇庆市 端州区')
  })

  it('完整地址带详细地址；脱敏视图（detail 为 null）只到区县', () => {
    expect(formatAddress({ ...receiver, detail: '星湖大道 1 号' })).toBe(
      '广东省 肇庆市 端州区 星湖大道 1 号',
    )
    expect(formatAddress({ ...receiver, detail: null })).toBe('广东省 肇庆市 端州区')
  })

  it('收货手机号：完整视图用完整号码，脱敏视图用 receiver_phone_masked', () => {
    expect(
      receiverPhoneText({ receiver_phone: '13800000001', receiver_phone_masked: '138****0001' }),
    ).toBe('13800000001')
    expect(receiverPhoneText({ receiver_phone: null, receiver_phone_masked: '138****0001' })).toBe(
      '138****0001',
    )
  })
})

describe('Unicode 码点计数（NFR-017）', () => {
  it('扩展区汉字（𠮷、𪚥）计为 1 个字', () => {
    expect('𠮷'.length).toBe(2) // UTF-16 码元为 2
    expect(codePointLength('𠮷')).toBe(1)
    expect(codePointLength('砚铭𪚥')).toBe(3)
    expect(codePointLength('a𠮷b')).toBe(3)
  })

  it('空值为 0；trim 选项先去除首尾空白', () => {
    expect(codePointLength(null)).toBe(0)
    expect(codePointLength(undefined)).toBe(0)
    expect(codePointLength('  端砚  ')).toBe(6)
    expect(codePointLength('  端砚  ', { trim: true })).toBe(2)
  })

  it('截断不拆开代理对', () => {
    expect(truncateToCodePoints('𠮷𠮷𠮷', 2)).toBe('𠮷𠮷')
    expect(truncateToCodePoints('端𠮷砚', 2)).toBe('端𠮷')
    expect(truncateToCodePoints('端砚', 5)).toBe('端砚')
    expect(truncateToCodePoints('端砚', 0)).toBe('')
  })

  it('长度范围按去除首尾空白后的码点数', () => {
    expect(isCodePointLengthWithin(' 𠮷𠮷 ', 2, 20)).toBe(true)
    expect(isCodePointLengthWithin('𠮷', 2, 20)).toBe(false)
    expect(isCodePointLengthWithin('𠮷'.repeat(21), 2, 20)).toBe(false)
  })

  it('计数提示「n / 上限」', () => {
    expect(formatCountHint('𠮷𠮷', 500)).toBe('2 / 500')
    expect(formatCountHint(null, 500)).toBe('0 / 500')
  })
})
