package com.inkstone.message.service;

import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import com.inkstone.message.domain.NoticeEventType;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 消息模块登记的公共字典（API-395，database.md 5.14）。 */
@Component
public class MessageDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of("NOTICE_EVENT_TYPE", List.of(NoticeEventType.values()));
    }
}
