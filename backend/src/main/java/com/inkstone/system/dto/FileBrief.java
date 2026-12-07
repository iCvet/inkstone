package com.inkstone.system.dto;

/**
 * 文件对象精简形式（api/system.md 4.1「列表类接口为节省体积」；catalog.md 3.4 {@code main_image}、3.2 SKU 规格图）。
 */
public record FileBrief(Long fileId, String url, String thumbUrl, String thumbSmallUrl) {}
