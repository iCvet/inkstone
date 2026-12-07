package com.inkstone.culture.service;

import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import com.inkstone.culture.domain.ArchiveCheckpoint;
import com.inkstone.culture.domain.ArchiveVersionStatus;
import com.inkstone.culture.domain.KnowledgeCategory;
import com.inkstone.culture.domain.KnowledgeEntryStatus;
import com.inkstone.culture.domain.KnowledgeSourceType;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 文化内容模块登记的公共字典（API-395，database.md 5.4、5.5）。 */
@Component
public class CultureDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of(
                "ARCHIVE_VERSION_STATUS", List.of(ArchiveVersionStatus.values()),
                "ARCHIVE_CHECKPOINT", List.of(ArchiveCheckpoint.values()),
                "KNOWLEDGE_CATEGORY", List.of(KnowledgeCategory.values()),
                "KNOWLEDGE_ENTRY_STATUS", List.of(KnowledgeEntryStatus.values()),
                "KNOWLEDGE_SOURCE_TYPE", List.of(KnowledgeSourceType.values()));
    }
}
