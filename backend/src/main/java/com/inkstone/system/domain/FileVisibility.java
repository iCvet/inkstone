package com.inkstone.system.domain;

import com.inkstone.common.dict.DictEnum;

/** 文件可见性（database.md 5.15 `sys_file.visibility`）。 */
public enum FileVisibility implements DictEnum {
    PUBLIC("公开"),
    PRIVATE("私有");

    private final String label;

    FileVisibility(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
