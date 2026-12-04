package com.inkstone.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContainerImagesTest {

    @Test
    @DisplayName("集成测试容器与开发 Compose 锁定同一镜像标签")
    void containerImagesMatchDevCompose() throws IOException {
        String compose = Files.readString(Path.of("../deploy/docker-compose.dev.yml"), StandardCharsets.UTF_8);

        assertThat(compose)
                .contains("image: " + ContainerImages.MYSQL)
                .contains("image: " + ContainerImages.REDIS)
                .contains("image: " + ContainerImages.RABBITMQ);
    }
}
