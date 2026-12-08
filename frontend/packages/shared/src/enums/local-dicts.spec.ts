// 守卫测试：本地兜底字典以 database.md 第 5 节为期望（运行时解析文档，coding-standards 8.4；CR-T-004 建议 5(b)）
import { describe, expect, expectTypeOf, it } from 'vitest'
import {
  documentedCancelReasons,
  documentedDict,
  documentedStoneTypesByCategory,
} from '../../test/design-docs'
import type { CancelReason, OrderStatus, ProductCategory } from './codes'
import { DICT_TYPES, LOCAL_DICTS, type DictType } from './local-dicts'

/** 字典类型 → 第 5 节中该字段所在行的首列锚点（取消原因另有专表）。 */
const SECTION_5_ANCHORS: Record<Exclude<DictType, 'CANCEL_REASON'>, string> = {
  PRODUCT_CATEGORY: '`prd_product.category`',
  PRODUCT_TYPE: '`prd_product.product_type`',
  PRODUCT_STATUS: '`prd_product.status`',
  STONE_TYPE: '`prd_product.stone_type`',
  DRAINAGE_TYPE: '`prd_product.drainage_type`',
  ARCHIVE_VERSION_STATUS: '`cul_archive_version.status`',
  ARCHIVE_CHECKPOINT: '`cul_archive_version.failed_checkpoints`',
  KNOWLEDGE_CATEGORY: '`category`（条目与修订）',
  KNOWLEDGE_ENTRY_STATUS: '`cul_knowledge_entry.status`',
  KNOWLEDGE_SOURCE_TYPE: '`cul_knowledge_source.source_type`',
  SHOP_STATUS: '`shop.status`',
  APPLICATION_STATUS: '`shop_application.status`',
  ENTITY_TYPE: '`shop_application.entity_type`',
  EXPRESS_COMPANY: '快递公司（',
  ORDER_STATUS: '`trd_order.status`',
  AFTERSALE_TYPE: '`as_aftersale.aftersale_type`',
  AFTERSALE_STATUS: '`as_aftersale.status`',
  AFTERSALE_REASON: '`as_aftersale.reason`',
  SETTLEMENT_STATUS: '`stl_record.status`',
  PAY_CHANNEL: '`pay_payment.channel`',
  RETURN_BACK_REASON: '`pay_return_back.reason`',
  NOTICE_EVENT_TYPE: '`msg_notice.event_type`',
  FEEDBACK_REASON: '`gd_feedback.reason`',
}

const codesAndLabels = (type: DictType) =>
  LOCAL_DICTS[type].map(({ code, label }) => ({ code, label }))

describe('本地兜底字典与 database.md 第 5 节一致', () => {
  it('覆盖 API-395 的全部 24 种字典类型', () => {
    expect(DICT_TYPES).toHaveLength(24)
    expect(Object.keys(LOCAL_DICTS).sort()).toEqual([...DICT_TYPES].sort())
  })

  it.each(Object.entries(SECTION_5_ANCHORS) as [DictType, string][])(
    '%s：编码、中文名与顺序相同',
    (type, anchor) => {
      expect(codesAndLabels(type)).toEqual(documentedDict(anchor))
    },
  )

  it('CANCEL_REASON：中文名取商家端 / 运营端写法，extra 带三端写法（5.9 取消原因与三端展示）', () => {
    const documented = documentedCancelReasons()
    expect(codesAndLabels('CANCEL_REASON')).toEqual(
      documented.map(({ code, label }) => ({ code, label })),
    )
    expect(LOCAL_DICTS.CANCEL_REASON.map((e) => e.extra)).toEqual(
      documented.map((d) => ({ buyer_label: d.buyerLabel, merchant_label: d.merchantLabel })),
    )
  })

  it('STONE_TYPE extra.allowed_categories 与 5.3 石种说明一致', () => {
    const byCategory = documentedStoneTypesByCategory()
    for (const entry of LOCAL_DICTS.STONE_TYPE) {
      const expected = (['INKSTONE', 'TEA_TRAY'] as const).filter((c) =>
        byCategory[c].includes(entry.code),
      )
      expect(entry.extra.allowed_categories, entry.code).toEqual(expected)
    }
  })

  it('每种字典 sort 从 1 连续递增、编码不重复', () => {
    for (const type of DICT_TYPES) {
      const entries = LOCAL_DICTS[type]
      expect(entries.map((e) => e.sort)).toEqual(entries.map((_, i) => i + 1))
      expect(new Set(entries.map((e) => e.code)).size).toBe(entries.length)
    }
  })

  it('ARCHIVE_CHECKPOINT 每项带审核页全文 full_text', () => {
    for (const entry of LOCAL_DICTS.ARCHIVE_CHECKPOINT) {
      expect(typeof entry.extra.full_text).toBe('string')
      expect((entry.extra.full_text as string).length).toBeGreaterThan(entry.label.length)
    }
  })
})

describe('codes.ts 字典枚举由本地字典推导（CR-T-005 问题 2）', () => {
  it('联合类型即本地字典编码（编译期检查，typecheck 时生效）', () => {
    expectTypeOf<OrderStatus>().toEqualTypeOf<
      'PENDING_PAYMENT' | 'PENDING_SHIPMENT' | 'SHIPPED' | 'COMPLETED' | 'CANCELLED' | 'CLOSED'
    >()
    expectTypeOf<ProductCategory>().toEqualTypeOf<'INKSTONE' | 'TEA_TRAY' | 'ORNAMENT'>()
    expectTypeOf<CancelReason>().not.toEqualTypeOf<string>()
    // 运行时：联合类型的取值与本地字典条目一一对应
    const orderStatuses: OrderStatus[] = [
      'PENDING_PAYMENT',
      'PENDING_SHIPMENT',
      'SHIPPED',
      'COMPLETED',
      'CANCELLED',
      'CLOSED',
    ]
    expect(LOCAL_DICTS.ORDER_STATUS.map((e) => e.code)).toEqual(orderStatuses)
  })
})
