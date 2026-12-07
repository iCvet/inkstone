package com.inkstone.culture.domain;

import com.inkstone.common.dict.DictEnum;

/** 知识条目分类（database.md 5.5，固定 9 类，声明顺序即展示顺序）。 */
public enum KnowledgeCategory implements DictEnum {
    ORIGIN("名砚与产地"),
    PIT("坑口"),
    STONE_PATTERN("石品花纹"),
    SHAPE("形制"),
    CARVING_THEME("雕刻题材与寓意"),
    CRAFT("制作工艺"),
    TEA_TRAY_ORNAMENT("石茶盘与摆件"),
    CARE("使用与保养"),
    HISTORY("历史与典故");

    private final String label;

    KnowledgeCategory(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
