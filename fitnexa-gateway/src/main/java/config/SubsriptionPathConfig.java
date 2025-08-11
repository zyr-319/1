package com.fitnexa.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

import lombok.Data;

@Data
@Configuration
@ConfigurationProperties(prefix = "fitnexa.subscription")
public class SubsriptionPathConfig {

    private List<Forbid> forbids;

    @Data
    public static class Forbid {
        private String lazyPath;
        private String method;
        private String strictPath;
        private List<DailyLimit> dailyLimits;
    }

    @Data
    public static class DailyLimit {
        private String path;
        private Integer count;
    }
}
