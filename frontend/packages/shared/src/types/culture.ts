// 档案内容、档案版本摘要与知识条目内容（api/culture.md 第 4 节，响应形式）
import type {
  ArchiveCheckpoint,
  ArchiveVersionStatus,
  KnowledgeCategory,
  KnowledgeSourceType,
} from '../enums/codes'
import type { DateOnly, DateTime } from './common'
import type { FileRef } from './system'

/** 石品花纹：从知识库选取（`knowledge_entry_id` 为条目 ID）或自行填写（为 null）。 */
export interface ArchivePattern {
  knowledge_entry_id: number | null
  name: string
}

/** 参考依据（响应形式：`images` 为私有图片的 FileRef，无图片为 `[]`）。 */
export interface ArchiveReference {
  content: string
  images: FileRef[]
}

/**
 * 档案内容（culture.md 4.1 响应形式）。买家端（API-042 `culture_story`）不返回
 * `is_evidence_involved`、`references`、`is_pledged`，故这三项为可选。
 */
export interface ArchiveContent {
  stone_origin: string | null
  pit: string | null
  patterns: ArchivePattern[]
  pattern_note: string | null
  shape: string | null
  carving_theme: string | null
  meaning: string | null
  author_name: string | null
  author_intro: string | null
  creation_story: string | null
  craft_note: string | null
  care_note: string | null
  is_evidence_involved?: boolean | null
  references?: ArchiveReference[]
  images: FileRef[]
  is_pledged?: boolean
}

/** 档案版本摘要（culture.md 4.2）。 */
export interface ArchiveVersionBrief {
  archive_version_id: number
  version_no: number
  status: ArchiveVersionStatus
  status_label: string
  is_effective: boolean
  submitted_at: DateTime | null
  reviewed_at: DateTime | null
  reviewer_name: string | null
  reject_reason: string | null
  failed_checkpoints: ArchiveCheckpoint[]
  offline_reason: string | null
  offline_at: DateTime | null
  voided_at: DateTime | null
  created_at: DateTime
  updated_at: DateTime
}

/** 知识条目出处（与 `cul_knowledge_source` 列同名）。 */
export interface EntrySource {
  sort_no: number
  source_type: KnowledgeSourceType
  title: string
  author: string | null
  publisher: string | null
  publish_year: number | null
  url: string | null
  accessed_on: DateOnly | null
}

/** 知识条目内容（culture.md 4.3 响应形式）：草稿可能缺少标题、分类、正文。 */
export interface EntryContent {
  title: string | null
  category: KnowledgeCategory | null
  aliases: string[]
  body: string | null
  sources: EntrySource[]
  images: FileRef[]
}
