package com.inkstone.product.domain;

/**
 * 上架必填检查的一项问题（12001 {@code data.problems[]}，api/product.md 2 节）：{@code field} 为 4.1 {@code ProductForm} 的字段路径。
 *
 * @param code {@link #REQUIRED} 或 {@link #MIN_COUNT}
 */
public record ListingProblem(String field, String code, String message) {

    public static final String REQUIRED = "REQUIRED";
    public static final String MIN_COUNT = "MIN_COUNT";

    static ListingProblem required(String field, String message) {
        return new ListingProblem(field, REQUIRED, message);
    }
}
