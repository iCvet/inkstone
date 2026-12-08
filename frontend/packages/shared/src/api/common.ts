// 公共接口（`/api/v1/common/`，无身份）
import type { DictsResponse } from '../enums/dictionary'
import type { DictType } from '../enums/local-dicts'
import type { ApiClient } from './client'

/** API-395 公共字典：不传 `types` 返回全部（api/system.md）。 */
export function getDicts(client: ApiClient, types?: readonly DictType[]): Promise<DictsResponse> {
  return client.get<DictsResponse>(
    '/common/dicts',
    types?.length ? { types: types.join(',') } : undefined,
  )
}
