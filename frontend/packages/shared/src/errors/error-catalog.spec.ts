// 守卫测试：错误码目录与失败响应 data 键以设计文档为期望（运行时解析 api.md 与 15 个分册，coding-standards 8.4）
import { describe, expect, it } from 'vitest'
import { documentedErrorCodes, documentedErrorDataKeys } from '../../test/design-docs'
import { ERROR_CODES, ERROR_MESSAGES } from './catalog'
import { ERROR_DATA_KEYS, hasErrorData } from './data-map'
import { templatePlaceholders } from './message'

const catalogCodes = Object.keys(ERROR_MESSAGES).map(Number)

describe('错误码目录与 api.md 第 2 节、各分册错误码表一致', () => {
  const documented = documentedErrorCodes()

  it('码号集合相同（差异为 0）', () => {
    expect([...catalogCodes].sort()).toEqual([...documented.keys()].sort())
  })

  it('逐码文案与设计文档相同', () => {
    for (const code of catalogCodes) {
      expect(ERROR_MESSAGES[code as keyof typeof ERROR_MESSAGES], `${code}`).toBe(
        documented.get(code)?.message,
      )
    }
  })

  it('常量名与码一一对应、不重号', () => {
    const values = Object.values(ERROR_CODES)
    expect(new Set(values).size).toBe(values.length)
    expect([...values].sort()).toEqual([...catalogCodes].sort())
  })
})

describe('失败响应 data 键与 api.md 2.5 逐码一致（ErrorDataMap）', () => {
  const documented = documentedErrorDataKeys()

  it('2.5 覆盖的码与 ERROR_DATA_KEYS 相同，键集合与顺序相同', () => {
    const actual = new Map(
      Object.entries(ERROR_DATA_KEYS).map(([code, keys]) => [Number(code), [...keys]]),
    )
    expect(new Map([...actual].sort(([a], [b]) => a - b))).toEqual(
      new Map([...documented].sort(([a], [b]) => a - b)),
    )
  })

  it('2.5 表解析：只取顶层键，「不带 data」的 26006 无键，50000 只有 failed_step', () => {
    expect(documented.get(18011)).toEqual(['problem_items'])
    expect(documented.get(25001)).toEqual(['name', 'range_text', 'min_value', 'max_value', 'unit'])
    expect(documented.has(26006)).toBe(false)
    expect(documented.get(50000)).toEqual(['failed_step'])
  })

  it('每个文案占位符都是该码的 data 键（api.md 1.4：占位符名 = 键名）', () => {
    for (const code of catalogCodes) {
      const placeholders = templatePlaceholders(ERROR_MESSAGES[code as keyof typeof ERROR_MESSAGES])
      if (placeholders.length === 0) continue
      expect(hasErrorData(code), `${code} 有占位符却不在 2.5`).toBe(true)
      const keys: readonly string[] = ERROR_DATA_KEYS[code as keyof typeof ERROR_DATA_KEYS]
      expect(keys, `${code}`).toEqual(expect.arrayContaining(placeholders))
    }
  })
})
