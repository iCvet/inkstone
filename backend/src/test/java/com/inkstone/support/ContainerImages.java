package com.inkstone.support;

/** 集成测试容器镜像：与 deploy/docker-compose.dev.yml 锁定同一标签（由 ContainerImagesTest 校验）。 */
public final class ContainerImages {

    public static final String MYSQL = "mysql:8.4.13";
    public static final String REDIS = "redis:8.12.0-alpine";
    public static final String RABBITMQ = "rabbitmq:4.4.1-management";

    private ContainerImages() {}
}
