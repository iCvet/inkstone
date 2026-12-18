package com.inkstone.product.service;

import com.inkstone.product.domain.DescriptionBlock;
import com.inkstone.product.domain.DescriptionBlockType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code prd_product.description} JSON 列的读写：{@code [{"type":"TEXT","text":"…"},{"type":"IMAGE","file_id":12}]}，与接口中的描述块同形
 * （api/product.md 4.1）。空描述存 NULL。
 */
@Component
class DescriptionCodec {

    private static final TypeReference<List<Map<String, Object>>> BLOCKS = new TypeReference<>() {};

    private final JsonMapper jsonMapper;

    DescriptionCodec(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    String toJson(List<DescriptionBlock> blocks) {
        if (blocks.isEmpty()) {
            return null;
        }
        List<Map<String, Object>> stored = new ArrayList<>();
        for (DescriptionBlock block : blocks) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", block.type().code());
            if (block.isImage()) {
                item.put("file_id", block.fileId());
            } else {
                item.put("text", block.text());
            }
            stored.add(item);
        }
        return jsonMapper.writeValueAsString(stored);
    }

    List<DescriptionBlock> fromJson(String json) {
        if (json == null) {
            return List.of();
        }
        List<DescriptionBlock> blocks = new ArrayList<>();
        for (Map<String, Object> item : jsonMapper.readValue(json, BLOCKS)) {
            if (DescriptionBlockType.IMAGE.code().equals(item.get("type"))) {
                blocks.add(DescriptionBlock.image(((Number) item.get("file_id")).longValue()));
            } else {
                blocks.add(DescriptionBlock.text((String) item.get("text")));
            }
        }
        return blocks;
    }
}
