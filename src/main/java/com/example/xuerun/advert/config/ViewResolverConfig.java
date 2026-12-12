package com.example.xuerun.advert.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.view.freemarker.FreeMarkerConfig;
import org.springframework.web.servlet.view.freemarker.FreeMarkerViewResolver;

/**
 * 显式声明 FreeMarker 视图解析器，保证 .ftl 模板优先于默认的转发视图解析器。
 */
@Configuration
public class ViewResolverConfig {

    @Bean
    public FreeMarkerViewResolver freeMarkerViewResolver(FreeMarkerConfig freeMarkerConfig) {
        FreeMarkerViewResolver resolver = new FreeMarkerViewResolver();
        resolver.setCache(false);
        resolver.setPrefix("");
        resolver.setSuffix(".ftl");
        resolver.setContentType("text/html;charset=UTF-8");
        resolver.setOrder(0);
        return resolver;
    }
}
