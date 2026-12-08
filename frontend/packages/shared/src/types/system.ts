// 文件与操作记录（api/system.md 4.1、4.3）
import type { FilePurpose, FileVisibility, OperatorType } from '../enums/codes'
import type { DateTime } from './common'

/** 文件对象（system.md 4.1）。私有文件的 `url` / `thumb_url` 为带签名地址，原样使用、不拼接。 */
export interface FileRef {
  file_id: number
  purpose: FilePurpose
  visibility: FileVisibility
  url: string
  thumb_url: string | null
  thumb_small_url: string | null
  mime_type: string
  size_bytes: number
  width: number | null
  height: number | null
  duration_sec: number | null
}

/** 文件对象精简形式（列表卡片、规格图：system.md 4.1「只返回 file_id、url、thumb_url」+ `thumb_small_url`，catalog.md 3.4）。 */
export interface FileBrief {
  file_id: number
  url: string
  thumb_url: string | null
  thumb_small_url: string | null
}

/** 操作记录（system.md 4.3；响应字段名统一为 `operation_records`，时间倒序）。 */
export interface OperationRecord {
  occurred_at: DateTime
  operator_type: OperatorType
  /** `SYSTEM` 为 null；买家视图中运营为 null（前端显示「平台」） */
  operator_name: string | null
  /** 动作编码（database.md 5.17） */
  action: string
  /** 动作中文名（服务端映射，后台直接展示） */
  action_label: string
  note: string | null
}
