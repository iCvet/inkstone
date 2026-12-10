/**
 * {@code IntegrationTestBaseArchRuleSelfTest} 的夹具：另写 {@code @SpringBootTest} 的违规样例（直接、经元注解、经继承）与继承
 * {@code IntegrationTestBase} 的合规样例。类名不以 Test / IT 结尾，不会被 Surefire / Failsafe 当作测试运行；只由 ArchUnit 读取字节码。
 */
package com.inkstone.architecture.fixture.itbase;
