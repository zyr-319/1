package com.fitnexa.config;

import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.ConfigType;
import com.alibaba.nacos.api.config.listener.AbstractListener;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.common.utils.IoUtils;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.stream.Collectors;

import javax.annotation.Nonnull;
import javax.annotation.PostConstruct;

public interface ItemNacosExternalConfig extends ItemExternalConfig {

    ConfigService getConfigService();

    List<String> getGroups();

    // last group is unique group
    default String getUniqueGroup() {
        return getGroups() == null || getGroups().isEmpty()
            ? null
            : getGroups().get(getGroups().size() - 1);
    }

    String getDataId();

    default String getInitPropertyFile() {
        return null;
    }

    default ConfigType getInitConfigPropertyFileType() {
        return ConfigType.PROPERTIES;
    }

    void innerReceive(String group, @Nonnull String configInfo);

    @PostConstruct
    default void init() throws NacosException, IOException {
        if (getDataId().isEmpty() || getGroups() == null || getGroups().isEmpty()) {
            return;
        }
        publishInitConfig();
        registerListener();
        initFromNacos();
    }

    default String getConfig(String group) {
        try {
            return getConfigService().getConfig(getDataId(), group, 5000);
        } catch (NacosException e) {
            e.printStackTrace();
        }
        return null;
    }

    default List<String> getConfig() throws NacosException {
        return getGroups().stream()
            .map(this::getConfig)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    @Override
    default void add(String key, String value) throws IOException {
        try {
            List<String> configs = getConfig();
            for (String config : configs) {
                Properties properties = new Properties();
                properties.load(new StringReader(config));
                properties.put(key, value);
                StringWriter writer = new StringWriter();
                properties.list(new PrintWriter(writer));
                publish(writer.getBuffer().toString());
            }
        } catch (NacosException e) {
            throw new IOException(e);
        }
    }

    @Override
    default String get(String key) throws IOException {
        try {
            List<String> configs = getConfig();
            Properties properties = new Properties();
            for (String config : configs) {
                properties.load(new StringReader(config));
            }

            return properties.getProperty(key);
        } catch (NacosException e) {
            throw new IOException(e);
        }
    }

    default void publishInitConfig() throws NacosException, IOException {
        String config = getConfig(getUniqueGroup());
        if (config == null || config.isEmpty()) {
            String content = "";
            URL defaultRouteConfig =
                Thread.currentThread().getContextClassLoader().getResource(getInitPropertyFile());
            if (defaultRouteConfig != null) {
                content =
                    IoUtils.toString(defaultRouteConfig.openStream(), StandardCharsets.UTF_8.toString());
            }
            publish(content);
        }
    }

    default void publish(String content) throws NacosException {
        getConfigService()
            .publishConfig(
                getDataId(), getUniqueGroup(), content, getInitConfigPropertyFileType().getType());
    }

    default void registerListener() throws NacosException {
        for (String group : getGroups()) {
            getConfigService()
                .getConfigAndSignListener(
                    getDataId(),
                    group,
                    5000,
                    new AbstractListener() {
                        @Override
                        public void receiveConfigInfo(String configInfo) {
                            if (configInfo != null) {
                                innerReceive(group, configInfo);
                            }
                        }
                    });
        }
    }

    default void initFromNacos() {
        for (String group : getGroups()) {
            String config = getConfig(group);
            if (config != null) {
                innerReceive(group, config);
            }
        }
    }
}
