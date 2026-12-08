package org.blsys.zyzstp.config;

import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.security.JwtAuthenticationInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final JwtAuthenticationInterceptor jwtAuthenticationInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtAuthenticationInterceptor)
                .addPathPatterns("/api/**") // 拦截所有 /api 路径
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/auth/register",
                        "/api/public/**",
                        "/api/diagnosis/symptoms",      // 症状列表允许匿名访问
                        "/api/diagnosis/symptom-names",
                        "/api/diagnosis/syndromes",
                        "/api/diagnosis/syndrome-names"
                );
    }
}
