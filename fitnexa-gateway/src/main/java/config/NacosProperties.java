package com.fitnexa.config;

import com.alibaba.nacos.api.config.ConfigType;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "fitnexa.nacos.gateway")
public class NacosProperties {

    private String pathFilterGroup;

    private Route route = new Route();

    public Route getRoute() {
        return route;
    }

    public String getPathFilterGroup() {
        return pathFilterGroup;
    }

    public void setPathFilterGroup(String pathFilterGroup) {
        this.pathFilterGroup = pathFilterGroup;
    }

    public void setRoute(Route route) {
        this.route = route;
    }

    private Config config = new Config();

    public Config getConfig() {
        return config;
    }

    public void setConfig(Config config) {
        this.config = config;
    }

    public static class Config {

        private String serverAddr;

        public void setServerAddr(String serverAddr) {
            this.serverAddr = serverAddr;
        }

        public String getServerAddr() {
            return serverAddr;
        }

    }

    public static class Route {
        private String dataId;

        private List<String> group;

        private ConfigType configType = ConfigType.JSON;

        public String getDataId() {
            return dataId;
        }

        public void setDataId(String dataId) {
            this.dataId = dataId;
        }

        public List<String> getGroup() {
            return group;
        }

        public void setGroup(List<String> group) {
            this.group = group;
        }

        public ConfigType getConfigType() {
            return configType;
        }

        public void setConfigType(ConfigType configType) {
            this.configType = configType;
        }
    }
}
