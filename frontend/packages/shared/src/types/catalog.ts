// 商品实时状态、SKU、商品卡片与来源跳转目标（api/catalog.md 第 3 节）
import type {
  ChunkSourceType,
  ProductCategory,
  ProductDisplayStatus,
  ProductStatus,
  ProductType,
} from '../enums/codes'
import type { DateTime, Money, ShopBrief } from './common'
import type { FileBrief } from './system'

/** 商品实时状态（catalog.md 3.1）：请求时计算，不落库。 */
export interface ProductLiveState {
  product_id: number
  /** 落库状态；买家端接口不返回 */
  product_status?: ProductStatus
  display_status: ProductDisplayStatus
  display_label: string
  is_listed: boolean
  is_purchasable: boolean
}

/** SKU 实时状态（catalog.md 3.2）。 */
export interface SkuLiveState {
  sku_id: number
  /** 0～2 个；孤品与无规格标准品为 `[]` */
  spec_value_ids: number[]
  /** 无规格为 `""` */
  spec_text: string
  price: Money
  stock: number
  is_sold_out: boolean
  /** 「仅剩 N 件」/「有货」/「已售罄」 */
  stock_hint: string
  /** `min(stock, 99)`；孤品固定 1 */
  max_buy_qty: number
  image: FileBrief | null
}

/** 商品卡片（catalog.md 3.4）：价格与状态为展示时的实时数据。 */
export interface ProductCard {
  product_id: number
  name: string
  product_type: ProductType
  category: ProductCategory
  main_image: FileBrief
  price: Money
  is_price_from: boolean
  display_status: ProductDisplayStatus
  display_label: string
  is_purchasable: boolean
  shop: ShopBrief
  listed_at: DateTime
}

/** 来源跳转目标（catalog.md 3.5）。 */
export interface SourceTarget {
  source_type: ChunkSourceType
  /** `ARCHIVE` →「[商品文化档案] {商品名称}」；`ENTRY` →「[平台知识库] {分类} · {条目标题}」 */
  display_title: string
  target: {
    kind: 'PRODUCT_CULTURE_STORY' | 'KNOWLEDGE_ENTRY'
    product_id: number | null
    /** `ARCHIVE` 时固定 `"culture-story"` */
    anchor: string | null
    knowledge_entry_id: number | null
  }
  source_version_id: number
}
