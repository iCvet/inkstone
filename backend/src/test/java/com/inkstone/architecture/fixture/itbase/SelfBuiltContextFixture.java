package com.inkstone.architecture.fixture.itbase;

import org.springframework.boot.test.context.SpringBootTest;

/** 违规：直接另写 {@code @SpringBootTest} 自建上下文。 */
@SpringBootTest
public class SelfBuiltContextFixture {}
