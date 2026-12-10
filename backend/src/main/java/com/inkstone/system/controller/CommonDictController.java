package com.inkstone.system.controller;

import com.inkstone.system.dto.DictsResponse;
import com.inkstone.system.service.DictQueryService;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 公共接口（任意端、无需登录）：API-395 公共字典。 */
@RestController
@RequestMapping("/api/v1/common")
public class CommonDictController {

    /** api/system.md API-395「缓存」：{@code Cache-Control: public, max-age=3600}。 */
    static final CacheControl CACHE_CONTROL =
            CacheControl.maxAge(Duration.ofHours(1)).cachePublic();

    private final DictQueryService dictQueryService;

    public CommonDictController(DictQueryService dictQueryService) {
        this.dictQueryService = dictQueryService;
    }

    /** API-395 公共字典：{@code types} 逗号分隔，不传返回全部。 */
    @GetMapping("/dicts")
    public ResponseEntity<DictsResponse> dicts(@RequestParam(name = "types", required = false) String types) {
        return ResponseEntity.ok().cacheControl(CACHE_CONTROL).body(new DictsResponse(dictQueryService.select(types)));
    }
}
