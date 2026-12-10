package com.inkstone.architecture.fixture.itbase;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

/** 不命中：{@code @WebMvcTest} 切片测试不以 {@code @SpringBootTest} 为元注解。 */
@WebMvcTest
public class SliceTestFixture {}
