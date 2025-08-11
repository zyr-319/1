package com.fitnexa.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "fitnexa.gateway")
public class CustomGatewayProperties {

    private String type;

    private String deployModel;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDeployModel() {
        return deployModel;
    }

    public void setDeployModel(String deployModel) {
        this.deployModel = deployModel;
    }

}
