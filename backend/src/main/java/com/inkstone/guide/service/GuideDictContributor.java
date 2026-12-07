package com.inkstone.guide.service;

import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import com.inkstone.guide.domain.FeedbackReason;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 导购模块登记的公共字典（API-395，database.md 5.6）。 */
@Component
public class GuideDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of("FEEDBACK_REASON", List.of(FeedbackReason.values()));
    }
}
