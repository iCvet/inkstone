// 守卫测试的期望来源：运行时解析设计文档（coding-standards 8.4），不在测试里手抄副本。
// 解析范围限定为 docs/03-design 下的 database.md、api.md、api/*.md（不含 reviews/）；解析失败或结果为空时抛错，使测试失败。
import { readdirSync, readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

/** 仓库根目录下的 docs/03-design（本文件位于 frontend/packages/shared/test/）。 */
const DESIGN_DIR = fileURLToPath(new URL('../../../../docs/03-design/', import.meta.url))

function readDoc(relativePath: string): string[] {
  return readFileSync(DESIGN_DIR + relativePath, 'utf8').split(/\r?\n/)
}

function fail(message: string): never {
  throw new Error(`设计文档解析失败：${message}`)
}

/** 按 Markdown 表格行拆分单元格（`\|` 为转义的竖线）；不是表格行返回 null。 */
export function tableCells(line: string): string[] | null {
  if (!line.startsWith('|')) return null
  const escapedBar = String.fromCharCode(0xe000) // 私用区字符 U+E000，临时替代转义的竖线；源码只写 ASCII，防止不可见字符被编辑器吞掉
  const cells = line
    .replaceAll('\\|', escapedBar)
    .split('|')
    .slice(1, -1)
    .map((cell) => cell.replaceAll(escapedBar, '|').trim())
  return cells.length > 0 ? cells : null
}

/** 去掉（可嵌套的）全角括注。 */
export function stripFullWidthParentheses(text: string): string {
  let depth = 0
  let kept = ''
  for (const ch of text) {
    if (ch === '（') depth++
    else if (ch === '）') depth = Math.max(0, depth - 1)
    else if (depth === 0) kept += ch
  }
  return kept
}

/** 单元格中代码样式（反引号）的片段。 */
export function codeSpans(text: string): string[] {
  return [...text.matchAll(/`([^`]+)`/g)].map((m) => m[1]!)
}

export interface DocumentedErrorCode {
  code: number
  httpStatus: number
  /** 统一文案；api.md 2.2 的「含义（统一文案）」列只取括注前的部分（与后端 ErrorCodeTest 口径相同）。 */
  message: string
  file: string
}

/** api.md 与 15 个分册中的错误码表（行首三列：码 | HTTP | 文案）；同一码多处登记时 HTTP 与文案必须一致。 */
export function documentedErrorCodes(): Map<number, DocumentedErrorCode> {
  const volumes = readdirSync(DESIGN_DIR + 'api')
    .filter((name) => name.endsWith('.md'))
    .sort()
    .map((name) => 'api/' + name)
  if (volumes.length !== 15) fail(`api/ 下应有 15 个分册，实际 ${volumes.length} 个`)
  const row = /^\| (\d{5}) \| (\d{3}) \| ([^|]+?) \|/
  const codes = new Map<number, DocumentedErrorCode>()
  for (const file of ['api.md', ...volumes]) {
    for (const line of readDoc(file)) {
      const m = row.exec(line)
      if (!m) {
        // 自检（CR-T-005 建议 5）：首列为 5 位码（可带反引号）、第二列为 HTTP 状态码的行即错误码登记行，
        // 格式变化（码加反引号、HTTP 列带说明等）时不得被静默跳过；2.5 data 键目录第二列是键名，不受影响
        if (/^\| *`?\d{5}`? *\| *`?\d{3}(?!\d)/.test(line))
          fail(`${file} 中的错误码行格式无法解析：${line}`)
        continue
      }
      const code = Number(m[1])
      const raw = m[3]!.trim()
      const message = code >= 40000 ? raw.split('（')[0]! : raw
      const entry = { code, httpStatus: Number(m[2]), message, file }
      const previous = codes.get(code)
      if (
        previous &&
        (previous.httpStatus !== entry.httpStatus || previous.message !== entry.message)
      ) {
        fail(`${code} 在 ${file} 与 ${previous.file} 中登记不一致`)
      }
      if (!previous) codes.set(code, entry)
    }
  }
  if (codes.size === 0) fail('错误码表解析结果为空')
  return codes
}

/** api.md 2.5「失败响应 data 键目录」：码 → 顶层键（去掉全角括注中的类型、嵌套字段与枚举值）；写明「不带 data」的码不计入。 */
export function documentedErrorDataKeys(): Map<number, string[]> {
  const lines = readDoc('api.md')
  const start = lines.findIndex((line) => line.startsWith('### 2.5 '))
  if (start < 0) fail('api.md 中找不到 2.5 节')
  const row = /^\| (\d{5}) \| ((?:[^|\\]|\\\|)+?) \|/
  const keys = new Map<number, string[]>()
  for (let i = start + 1; i < lines.length && !lines[i]!.startsWith('#'); i++) {
    const m = row.exec(lines[i]!)
    if (!m) continue
    const column = m[2]!
    if (column.includes('不带 `data`')) continue
    const rowKeys = codeSpans(stripFullWidthParentheses(column)).filter((k) =>
      /^[a-z][a-z0-9_]*$/.test(k),
    )
    if (rowKeys.length === 0) fail(`2.5 中 ${m[1]} 没有解析到键`)
    if (keys.has(Number(m[1]))) fail(`2.5 中 ${m[1]} 重复`)
    keys.set(Number(m[1]), rowKeys)
  }
  if (keys.size === 0) fail('2.5 表解析结果为空')
  return keys
}

export interface DocumentedDictEntry {
  code: string
  label: string
}

/** database.md 第 5 节的全部行（到第 6 节为止）。 */
function section5Lines(): string[] {
  const lines = readDoc('database.md')
  const start = lines.findIndex((line) => line.startsWith('## 5. '))
  const end = lines.findIndex((line, i) => i > start && line.startsWith('## 6. '))
  if (start < 0 || end < 0) fail('database.md 中找不到第 5 节')
  return lines.slice(start, end)
}

/** 中文名列的说明性括注与补充：迭代标注「（S3）」「（S4；…）」及其后的内容、「；」后的补充、加粗标记。 */
function normalizeLabelCell(cell: string): string {
  return cell
    .replace(/\*\*/g, '')
    .replace(/（S\d.*$/, '')
    .replace(/；.*$/, '')
    .trim()
}

/**
 * 第 5 节「表.字段 | 编码 | 中文名 | …」表中以 `anchor` 开头的字段：该行与其后首列为空的续行。
 * 一行多个编码时中文名按「/」与编码一一对应。`anchor` 必须恰好命中一行。
 */
export function documentedDict(anchor: string): DocumentedDictEntry[] {
  const lines = section5Lines()
  const hits = lines.flatMap((line, i) => (tableCells(line)?.[0]?.includes(anchor) ? [i] : []))
  if (hits.length !== 1) fail(`第 5 节中「${anchor}」应恰好命中 1 行，实际 ${hits.length} 行`)
  const entries: DocumentedDictEntry[] = []
  for (let i = hits[0]!; i < lines.length; i++) {
    const cells = tableCells(lines[i]!)
    if (!cells || (i > hits[0]! && cells[0] !== '')) break
    const codes = codeSpans(cells[1] ?? '')
    const labelCell = normalizeLabelCell(cells[2] ?? '')
    const labels = codes.length > 1 ? labelCell.split(/\s*\/\s*/) : [labelCell]
    if (codes.length === 0 || labels.length !== codes.length) {
      fail(
        `「${anchor}」第 ${i - hits[0]! + 1} 行编码 ${codes.length} 个、中文名 ${labels.length} 个`,
      )
    }
    codes.forEach((code, k) => entries.push({ code, label: labels[k]! }))
  }
  return entries
}

export interface DocumentedCancelReason extends DocumentedDictEntry {
  buyerLabel: string
  merchantLabel: string
}

/** 5.9「取消原因与三端展示」表：编码 | 触发 | 买家端 | 商家端 / 运营端 | …（中文名取商家端 / 运营端写法，与后端 label 相同）。 */
export function documentedCancelReasons(): DocumentedCancelReason[] {
  const lines = section5Lines()
  const header = lines.findIndex((line) => /^\| 编码 \| 触发 \| 买家端/.test(line))
  if (header < 0) fail('5.9 中找不到「取消原因与三端展示」表')
  const entries: DocumentedCancelReason[] = []
  for (let i = header + 2; i < lines.length; i++) {
    const cells = tableCells(lines[i]!)
    if (!cells) break
    const [code] = codeSpans(cells[0]!)
    if (!code) fail(`取消原因表第 ${i - header - 1} 行没有编码`)
    entries.push({ code, label: cells[3]!, buyerLabel: cells[2]!, merchantLabel: cells[3]! })
  }
  if (entries.length === 0) fail('取消原因表解析结果为空')
  return entries
}

/** 5.3 `prd_product.stone_type` 说明列：「砚台可选 …；石茶盘可选 …」→ 类目 → 可选石种编码。 */
export function documentedStoneTypesByCategory(): { INKSTONE: string[]; TEA_TRAY: string[] } {
  const line = section5Lines().find((l) => tableCells(l)?.[0]?.includes('`prd_product.stone_type`'))
  const note = line ? (tableCells(line)![3] ?? '') : ''
  const pick = (name: string) =>
    /([A-Z_]+(?:、[A-Z_]+)*)/.exec(note.split(`${name}可选 `)[1] ?? '')?.[1]?.split('、')
  const inkstone = pick('砚台')
  const teaTray = pick('石茶盘')
  if (!inkstone || !teaTray) fail('5.3 石种说明中找不到「砚台可选」「石茶盘可选」')
  return { INKSTONE: inkstone, TEA_TRAY: teaTray }
}
