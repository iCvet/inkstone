package com.inkstone.culture.domain;

import com.inkstone.common.dict.DictEnum;
import java.util.Map;

/**
 * 文化档案审核要点（database.md 5.4 `cul_archive_version.failed_checkpoints`）：驳回时可勾选的不符要点，
 * 全文取自 PRD REQ-012 规则 3 a–f（公共字典 {@code extra.full_text}）。
 */
public enum ArchiveCheckpoint implements DictEnum {
    A_CONSISTENT("内容与实物图、类目属性一致", "内容与商品实物图、类目属性一致（如石种、题材）"),
    B_EVIDENCE("典故人物获奖附可核验依据", "历史典故、历史人物关联、获奖等陈述附有可以核验的依据"),
    C_NO_EXAGGERATION("无夸大或投资性宣传", "没有夸大或投资性宣传（如「必定升值」「保值首选」）"),
    D_NO_ANTIQUE("无暗示文物古董", "现代工艺品没有暗示文物或古董属性的表述"),
    E_NO_INSTRUCTION_OR_ADS("无指令性文字推广联系方式外链", "没有指令性文字、与商品无关的推广、联系方式或外部链接"),
    F_LEGAL("无违法违规", "没有违法违规内容");

    private final String label;
    private final String fullText;

    ArchiveCheckpoint(String label, String fullText) {
        this.label = label;
        this.fullText = fullText;
    }

    @Override
    public String label() {
        return label;
    }

    /** 审核页显示的要点全文。 */
    public String fullText() {
        return fullText;
    }

    @Override
    public Map<String, Object> extra() {
        return Map.of("full_text", fullText);
    }
}
