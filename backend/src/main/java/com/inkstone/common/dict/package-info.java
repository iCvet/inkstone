/**
 * 枚举字典（database.md 第 5 节）：带中文名的枚举接口、按编码的白名单转换，以及公共字典（API-395）的数据源。
 * 枚举本身按所属模块放在各模块 domain；各模块经 {@link com.inkstone.common.dict.DictContributor} 登记对外字典。
 *
 * <p>跨模块共用的固定枚举：只有当最下层的使用方位于所属模块下层时才下移到本包，只放纯枚举、不带业务规则，由架构师在
 * architecture.md 3.2 登记（目前只有 {@link com.inkstone.common.dict.ProductCategory}，V1.5）。
 */
package com.inkstone.common.dict;
