// 枚举中文名的取用入口：API-395 加载成功后以服务端为准，否则用本地兜底（local-dicts.ts）。
import { DICT_TYPES, LOCAL_DICTS, type DictEntry, type DictType, type Dicts } from './local-dicts'

/** API-395 响应 data：`{ dicts: { <类型>: DictEntry[] } }`（未知类型忽略）。 */
export interface DictsResponse {
  dicts: Partial<Record<string, DictEntry[]>>
}

/** 服务端字典与本地兜底的差异（用于开发期校对，不影响展示：展示以服务端为准）。 */
export interface DictDifference {
  type: DictType
  code: string
  /**
   * `missing_local`：服务端有、本地无；`missing_remote`：本地有、服务端无；`label`：中文名不同；
   * `extra`：附加展示文字不同（`local` / `remote` 为 extra 的 JSON，键按字母序）
   */
  kind: 'missing_local' | 'missing_remote' | 'label' | 'extra'
  local?: string
  remote?: string
}

/** 键按字母序的 JSON，用于比较 extra（服务端与本地的键顺序可能不同）。 */
function stableJson(value: unknown): string {
  return JSON.stringify(value, (_key, v: unknown) =>
    v !== null && typeof v === 'object' && !Array.isArray(v)
      ? Object.fromEntries(Object.entries(v).sort(([a], [b]) => (a < b ? -1 : a > b ? 1 : 0)))
      : v,
  )
}

/** 逐类型比对两份字典的编码、中文名与 extra（只比对服务端返回了的类型）。 */
export function diffDicts(
  local: Readonly<Dicts>,
  remote: Partial<Record<string, readonly DictEntry[]>>,
): DictDifference[] {
  const differences: DictDifference[] = []
  for (const type of DICT_TYPES) {
    const remoteEntries = remote[type]
    if (!remoteEntries) continue
    const localByCode = new Map(local[type].map((e) => [e.code, e]))
    const remoteByCode = new Map(remoteEntries.map((e) => [e.code, e]))
    for (const r of remoteEntries) {
      const l = localByCode.get(r.code)
      if (!l) differences.push({ type, code: r.code, kind: 'missing_local', remote: r.label })
      else if (l.label !== r.label)
        differences.push({ type, code: r.code, kind: 'label', local: l.label, remote: r.label })
      else {
        const localExtra = stableJson(l.extra ?? {})
        const remoteExtra = stableJson(r.extra ?? {})
        if (localExtra !== remoteExtra)
          differences.push({
            type,
            code: r.code,
            kind: 'extra',
            local: localExtra,
            remote: remoteExtra,
          })
      }
    }
    for (const l of local[type]) {
      if (!remoteByCode.has(l.code))
        differences.push({ type, code: l.code, kind: 'missing_remote', local: l.label })
    }
  }
  return differences
}

/**
 * 取消原因的展示端（ux-spec 5.7.1）：买家端用 `extra.buyer_label`（两种系统下架原因都显示「商品已下架」），
 * 商家端与运营端用 `extra.merchant_label`（能区分全部 6 项）。
 */
export type CancelReasonSide = 'buyer' | 'back_office'

export interface Dictionary {
  /**
   * 中文名；未知编码原样返回编码（不吞掉数据），`null` / `undefined` 返回空串。
   * 取消原因（`CANCEL_REASON`）的中文名是商家端 / 运营端写法，页面一律改用 `cancelReasonLabel` 按端取文字。
   */
  label(type: DictType, code: string | null | undefined): string
  /** 按展示端取取消原因文字；extra 缺对应写法时退回中文名，未知编码原样返回，空值返回空串。 */
  cancelReasonLabel(code: string | null | undefined, side: CancelReasonSide): string
  /** 某类型的全部条目（按 `sort`），用于下拉选项等。 */
  entries(type: DictType): readonly DictEntry[]
  /** 单个条目（含 `extra`）；未知编码为 `undefined`。 */
  entry(type: DictType, code: string): DictEntry | undefined
  /** 用 API-395 的响应覆盖对应类型，返回与本地兜底的差异。 */
  apply(response: DictsResponse): DictDifference[]
  /** 是否已应用过服务端字典。 */
  readonly isRemoteLoaded: boolean
}

/** 创建字典实例（应用启动时创建一个，经 `apply` 用 API-395 结果校对；测试可各自创建）。 */
export function createDictionary(local: Readonly<Dicts> = LOCAL_DICTS): Dictionary {
  const current = new Map<DictType, readonly DictEntry[]>(DICT_TYPES.map((t) => [t, local[t]]))
  let remoteLoaded = false

  const entries = (type: DictType) => current.get(type) ?? []
  const entry = (type: DictType, code: string) => entries(type).find((e) => e.code === code)

  return {
    label(type, code) {
      if (code === null || code === undefined) return ''
      return entry(type, code)?.label ?? code
    },
    cancelReasonLabel(code, side) {
      if (code === null || code === undefined) return ''
      const found = entry('CANCEL_REASON', code)
      if (!found) return code
      const text = found.extra[side === 'buyer' ? 'buyer_label' : 'merchant_label']
      return typeof text === 'string' && text !== '' ? text : found.label
    },
    entries,
    entry,
    apply(response) {
      const differences = diffDicts(local, response.dicts)
      for (const type of DICT_TYPES) {
        const remote = response.dicts[type]
        if (remote)
          current.set(
            type,
            [...remote].sort((a, b) => a.sort - b.sort),
          )
      }
      remoteLoaded = true
      return differences
    },
    get isRemoteLoaded() {
      return remoteLoaded
    },
  }
}
