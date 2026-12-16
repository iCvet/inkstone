package com.inkstone.integration.storage.local;

import com.inkstone.integration.storage.StoragePort;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * dev 没有 Nginx：把 {@code /files/pub/**} 映射到存储根目录的 {@code public/} 只读输出（architecture.md 3.4），前端经 Vite
 * {@code /files} 代理访问。静态资源处理器只接受 GET / HEAD、不列目录、不输出 {@code public/} 之外的文件。demo / test 由 Nginx 直出，
 * 不注册本映射。
 */
@Configuration(proxyBeanMethods = false)
@Profile("dev")
public class DevPublicFileConfig implements WebMvcConfigurer {

    private final Path publicDir;

    public DevPublicFileConfig(@Value("${inkstone.storage.root}") String root) {
        this.publicDir = Path.of(root).toAbsolutePath().normalize().resolve(StoragePort.PUBLIC_PREFIX);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler(LocalDiskStorage.PUBLIC_URL_PREFIX + "**")
                .addResourceLocations(new FileSystemResource(publicDir + "/"))
                .resourceChain(false)
                .addResolver(new InsideLocationResolver());
    }

    /** 与 Nginx 对全部响应下发的安全头一致。 */
    @Bean
    public FilterRegistrationBean<Filter> devPublicFileNosniffFilter() {
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>((request, response, chain) -> {
            ((HttpServletResponse) response).setHeader("X-Content-Type-Options", "nosniff");
            chain.doFilter(request, response);
        });
        registration.addUrlPatterns(LocalDiskStorage.PUBLIC_URL_PREFIX + "*");
        return registration;
    }

    /** 缺省的检查只比较路径文本，这里再按解析符号链接后的真实路径检查。 */
    private static final class InsideLocationResolver extends PathResourceResolver {

        @Override
        protected boolean checkResource(Resource resource, Resource location) throws IOException {
            return super.checkResource(resource, location)
                    && resource.getFile()
                            .toPath()
                            .toRealPath()
                            .startsWith(location.getFile().toPath().toRealPath());
        }
    }
}
