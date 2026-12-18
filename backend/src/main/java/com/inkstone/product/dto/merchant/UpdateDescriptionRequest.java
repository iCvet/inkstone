package com.inkstone.product.dto.merchant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** API-074 仅修改商品描述请求：{@code description} 规则同 4.1；传空数组表示清空描述。 */
public record UpdateDescriptionRequest(@NotNull List<@NotNull @Valid DescriptionBlockInput> description) {}
