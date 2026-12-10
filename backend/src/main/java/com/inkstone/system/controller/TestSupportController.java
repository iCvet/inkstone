package com.inkstone.system.controller;

import com.inkstone.common.dict.DictEnums;
import com.inkstone.system.domain.ResetDataset;
import com.inkstone.system.dto.OverrideParamRequest;
import com.inkstone.system.dto.OverrideParamResponse;
import com.inkstone.system.dto.ResetTestDataRequest;
import com.inkstone.system.dto.ResetTestDataResponse;
import com.inkstone.system.service.TestDataResetService;
import com.inkstone.system.service.TestParamOverrideService;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 测试辅助接口（api/system.md 第 1 节，仅 test profile 注册路由）：API-397 重置为种子数据、API-398 运行时覆盖参数。令牌由
 * {@code common/web} 的 {@code TestSupportTokenFilter} 在进入本控制器之前校验。
 */
@RestController
@Profile("test")
@RequestMapping("/api/v1/test-support")
public class TestSupportController {

    private final TestDataResetService resetService;
    private final TestParamOverrideService paramOverrideService;

    public TestSupportController(TestDataResetService resetService, TestParamOverrideService paramOverrideService) {
        this.resetService = resetService;
        this.paramOverrideService = paramOverrideService;
    }

    /** API-397 重置为种子数据；请求体可省略，{@code dataset} 缺省 {@code DEMO}。 */
    @PostMapping("/reset")
    public ResetTestDataResponse reset(@RequestBody(required = false) ResetTestDataRequest request) {
        String dataset = request == null || request.dataset() == null ? ResetDataset.DEMO.code() : request.dataset();
        return resetService.reset(DictEnums.fromCode(ResetDataset.class, dataset, "dataset"));
    }

    /** API-398 运行时覆盖参数。 */
    @PutMapping("/params/{code}")
    public OverrideParamResponse overrideParam(
            @PathVariable("code") String code, @RequestBody OverrideParamRequest request) {
        return paramOverrideService.override(code, request.paramValue(), request.item());
    }
}
