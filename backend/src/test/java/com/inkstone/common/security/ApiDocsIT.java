package com.inkstone.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.support.IntegrationTestBase;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** 接口文档（只在 dev 开启，architecture.md 6.1）：取自会话的身份不是请求参数，不得出现在文档中。 */
@AutoConfigureMockMvc
@TestPropertySource(properties = "springdoc.api-docs.enabled=true")
class ApiDocsIT extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("CurrentUser 与 Optional<CurrentUser> 参数不出现在接口文档中；其他参数照常显示")
    void hidesCurrentUser() throws Exception {
        String body = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        DocumentContext docs = JsonPath.parse(body);

        assertThat((Object) docs.read("$.paths['/api/v1/buyer/account/me'].get"))
                .isNotNull();
        assertThat((Object) docs.read("$.paths['/api/v1/buyer/auth/logout'].post"))
                .isNotNull();
        assertThat((Object) docs.read("$.paths['/api/v1/buyer/account/profile'].patch.requestBody"))
                .isNotNull();
        assertThat((Object) docs.read("$.paths['/api/v1/merchant/files'].post.requestBody.content"
                        + "['multipart/form-data'].schema.properties.file"))
                .isNotNull();
        assertThat(docs.<List<String>>read("$.paths['/api/v1/common/dicts'].get.parameters[*].name"))
                .contains("types");
        assertThat(docs.<List<String>>read("$..parameters[?(@.name == 'user')].name"))
                .isEmpty();
        assertThat(body).doesNotContain("CurrentUser", "tokenDigest", "token_digest");
    }
}
