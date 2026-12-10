package com.inkstone.system.domain;

import java.util.Optional;

/**
 * 技术配置类参数编码（database.md 5.16、PRD 4.3 的 P-10～P-18）：按环境写在 {@code application-*.yml}，不入库、运营后台只读展示；
 * test profile 可经 API-398 在进程内覆盖。不是库表取值，不登记为公共字典。
 */
public enum TechParamCode {
    P10("P-10", "短信验证码"),
    P11("P-11", "登录失败锁定"),
    P12("P-12", "导购输入与限流"),
    P13("P-13", "导购响应超时"),
    P14("P-14", "知识库变更生效时延上限"),
    P15("P-15", "转人工时附带的 AI 对话轮数"),
    P16("P-16", "客服会话无消息自动结束"),
    P17("P-17", "同一订单商品的售后申请次数上限"),
    P18("P-18", "大模型月度调用预算上限");

    private final String code;
    private final String label;

    TechParamCode(String code, String label) {
        this.code = code;
        this.label = label;
    }

    /** 编码（{@code P-10} 形式）。 */
    public String code() {
        return code;
    }

    /** 参数名称。 */
    public String label() {
        return label;
    }

    /** 按编码严格查找（区分大小写）；不存在时为空。 */
    public static Optional<TechParamCode> find(String code) {
        for (TechParamCode value : values()) {
            if (value.code.equals(code)) {
                return Optional.of(value);
            }
        }
        return Optional.empty();
    }
}
