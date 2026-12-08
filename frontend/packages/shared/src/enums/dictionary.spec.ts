import { describe, expect, it } from 'vitest'
import { createDictionary, diffDicts } from './dictionary'
import { LOCAL_DICTS, type DictEntry } from './local-dicts'

const entry = (code: string, label: string, sort: number): DictEntry => ({
  code,
  label,
  sort,
  extra: {},
})

describe('字典：API-395 优先，本地兜底', () => {
  it('未加载服务端字典时用本地兜底', () => {
    const dict = createDictionary()
    expect(dict.isRemoteLoaded).toBe(false)
    expect(dict.label('ORDER_STATUS', 'PENDING_PAYMENT')).toBe('待支付')
    expect(dict.label('PRODUCT_CATEGORY', 'TEA_TRAY')).toBe('石茶盘（茶海）')
    expect(dict.entry('CANCEL_REASON', 'SYSTEM_SHOP_FROZEN')?.extra.buyer_label).toBe('商品已下架')
    expect(dict.entries('SHOP_STATUS').map((e) => e.code)).toEqual(['OPEN', 'FROZEN'])
  })

  it('未知编码原样返回，空值返回空串', () => {
    const dict = createDictionary()
    expect(dict.label('ORDER_STATUS', 'NEW_STATUS')).toBe('NEW_STATUS')
    expect(dict.label('ORDER_STATUS', null)).toBe('')
    expect(dict.label('ORDER_STATUS', undefined)).toBe('')
    expect(dict.entry('ORDER_STATUS', 'NEW_STATUS')).toBeUndefined()
  })

  it('应用服务端字典后以服务端为准（按 sort 排序），未返回的类型仍用本地；返回差异', () => {
    const dict = createDictionary()
    const differences = dict.apply({
      dicts: {
        SHOP_STATUS: [entry('FROZEN', '已冻结', 2), entry('OPEN', '营业中（新）', 1)],
        UNKNOWN_TYPE: [entry('X', 'x', 1)],
      },
    })
    expect(dict.isRemoteLoaded).toBe(true)
    expect(dict.label('SHOP_STATUS', 'OPEN')).toBe('营业中（新）')
    expect(dict.entries('SHOP_STATUS').map((e) => e.code)).toEqual(['OPEN', 'FROZEN'])
    expect(dict.label('ORDER_STATUS', 'SHIPPED')).toBe('已发货')
    expect(differences).toEqual([
      { type: 'SHOP_STATUS', code: 'OPEN', kind: 'label', local: '营业中', remote: '营业中（新）' },
    ])
  })
})

describe('diffDicts：校对本地兜底与 API-395 输出', () => {
  it('两份一致时无差异', () => {
    expect(diffDicts(LOCAL_DICTS, { ...LOCAL_DICTS })).toEqual([])
  })

  it('报告服务端多出、本地多出与中文名不同', () => {
    const differences = diffDicts(LOCAL_DICTS, {
      DRAINAGE_TYPE: [
        entry('STORAGE', '储水式', 1),
        entry('DRAIN', '排水', 2),
        entry('NEW', '新', 3),
      ],
    })
    expect(differences).toEqual([
      { type: 'DRAINAGE_TYPE', code: 'DRAIN', kind: 'label', local: '排水式', remote: '排水' },
      { type: 'DRAINAGE_TYPE', code: 'NEW', kind: 'missing_local', remote: '新' },
      { type: 'DRAINAGE_TYPE', code: 'NONE', kind: 'missing_remote', local: '无' },
    ])
  })
})
