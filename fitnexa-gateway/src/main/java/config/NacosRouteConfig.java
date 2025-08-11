package com.fitnexa.config;

import com.fitnexa.repository.NacosRouteDefinitionRepository;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NacosRouteConfig {

    @Bean
    public NacosRouteDefinitionRepository nacosRouteDefinitionRepository() {
        return new NacosRouteDefinitionRepository();
    }
}
