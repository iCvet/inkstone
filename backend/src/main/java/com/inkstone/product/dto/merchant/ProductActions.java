package com.inkstone.product.dto.merchant;

import java.util.Map;

/**
 * 商家端商品的可用操作（api/product.md 4.2 {@code actions}），按 1 节状态表计算；店铺冻结时全部写操作为 {@code false}，存在的操作有业务原因的
 * 用业务原因，其余为「店铺已冻结」，另加 {@code edit} 键。
 *
 * @param canEdit 有「编辑」或「编辑描述」入口
 * @param isDescriptionOnly 编辑只能改商品描述（已锁定、已售出）
 * @param disabledReasons 不可用操作的原因，键为 {@code list} / {@code delete} / {@code delist}（店铺冻结时另有 {@code edit}）；该状态下本就没有
 *     的操作不出现
 */
public record ProductActions(
        Boolean canEdit,
        Boolean isDescriptionOnly,
        Boolean canList,
        Boolean canDelist,
        Boolean canDelete,
        Map<String, String> disabledReasons) {

    public ProductActions {
        disabledReasons = Map.copyOf(disabledReasons);
    }
}
