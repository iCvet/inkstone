package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 分页入参（api.md 1.5）：缺省值、上限与越界页返回最后一页。 */
class PageQueryTest {

    @Test
    @DisplayName("未传 page 取 1，未传 page_size 取接口缺省值")
    void defaults() {
        assertThat(PageQuery.of(null, null, 10)).isEqualTo(new PageQuery(1, 10));
        assertThat(PageQuery.of(3, 50, 10)).isEqualTo(new PageQuery(3, 50));
    }

    @ParameterizedTest
    @CsvSource({"0,20", "1,0", "1,51", "-1,20"})
    @DisplayName("page 从 1 开始，page_size 为 1–50")
    void rejectsOutOfRange(int page, int pageSize) {
        assertThatThrownBy(() -> new PageQuery(page, pageSize)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({"0,20,page", "-1,20,page", "1,0,page_size", "1,51,page_size"})
    @DisplayName("of：越界的 page / page_size 给 40001 字段错误 INVALID，不落到 50000")
    void ofRejectsWithFieldError(int page, int pageSize, String field) {
        assertThatThrownBy(() -> PageQuery.of(page, pageSize, 20)).isInstanceOfSatisfying(BizException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID);
            assertThat(e.getFieldErrors()).singleElement().satisfies(item -> {
                assertThat(item.field()).isEqualTo(field);
                assertThat(item.code()).isEqualTo(FieldErrorItem.INVALID);
            });
        });
    }

    @ParameterizedTest
    @CsvSource({
        // page, pageSize, total, expectedPage
        "1,20,0,1",
        "5,20,0,1",
        "3,20,41,3",
        "4,20,41,3",
        "99,20,40,2",
        "2,50,50,1"
    })
    @DisplayName("页码超出范围返回最后一页，total = 0 时为第 1 页")
    void clampToLastPage(int page, int pageSize, long total, int expectedPage) {
        PageQuery clamped = new PageQuery(page, pageSize).clampTo(total);

        assertThat(clamped.page()).isEqualTo(expectedPage);
        assertThat(clamped.pageSize()).isEqualTo(pageSize);
    }

    @Test
    @DisplayName("偏移量 = (page - 1) × page_size")
    void offset() {
        assertThat(new PageQuery(1, 20).offset()).isZero();
        assertThat(new PageQuery(3, 20).offset()).isEqualTo(40);
    }
}
