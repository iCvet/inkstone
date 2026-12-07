package com.inkstone.system.domain;

import com.inkstone.common.dict.DictEnum;

/** 文件用途（database.md 5.15 `sys_file.purpose`；格式、大小与端白名单见 api/system.md 4.2）。 */
public enum FilePurpose implements DictEnum {
    PRODUCT_IMAGE("商品实物图 / 规格图"),
    PRODUCT_VIDEO("商品视频"),
    DESCRIPTION_IMAGE("商品描述配图"),
    ARCHIVE_IMAGE("档案配图"),
    REFERENCE_IMAGE("档案参考依据图片"),
    KNOWLEDGE_IMAGE("知识条目配图"),
    SHOP_LOGO("店铺 Logo"),
    QUALIFICATION("入驻资质"),
    WORKS_IMAGE("代表作品图"),
    AFTERSALE_EVIDENCE("售后凭证"),
    REJECT_EVIDENCE("商家拒绝 / 验货凭证"),
    CS_IMAGE("客服图片");

    private final String label;

    FilePurpose(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
