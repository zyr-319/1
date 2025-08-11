package com.fitnexa.repository;

import static java.util.Collections.synchronizedMap;

import com.fitnexa.config.CustomGatewayProperties;
import com.fitnexa.config.ItemNacosExternalConfig;
import com.fitnexa.config.NacosProperties;
import com.fitnexa.constant.DeployTypeEnum;

import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.ConfigType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionRepository;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.util.ObjectUtils;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Collectors;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class NacosRouteDefinitionRepository
    implements RouteDefinitionRepository, ItemNacosExternalConfig {

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    ConfigService configService;

    @Autowired
    NacosProperties nacosProperties;

    @Autowired
    CustomGatewayProperties gatewayProperties;

    // key group
    private final Map<String, List<RouteDefinition>> nacosGroupRoutes =
        synchronizedMap(new LinkedHashMap<>());

    private final Map<String, RouteDefinition> routes = synchronizedMap(new LinkedHashMap<>());

    @Override
    public ConfigService getConfigService() {
        return configService;
    }

    @Override
    public List<String> getGroups() {
        return nacosProperties.getRoute().getGroup();
    }

    @Override
    public String getDataId() {
        return nacosProperties.getRoute().getDataId();
    }

    @Override
    public String getInitPropertyFile() {
        return DeployTypeEnum.valueOf(gatewayProperties.getDeployModel()).getRouteFile();
    }

    @Override
    public ConfigType getInitConfigPropertyFileType() {
        return nacosProperties.getRoute().getConfigType();
    }

    @Override
    public void innerReceive(String group, String configInfo) {
        try {
            List<RouteDefinition> routeDefinitions =
                objectMapper.readValue(configInfo, new TypeReference<List<RouteDefinition>>() {
                });
            nacosGroupRoutes.put(group, routeDefinitions);

            List<RouteDefinition> routeDefinitionList =
                nacosGroupRoutes.entrySet().stream()
                    .sorted(Comparator.comparingInt(entry -> getGroups().indexOf(entry.getKey())))
                    .map(Entry::getValue)
                    .flatMap(Collection::stream)
                    .collect(Collectors.toList());

            updateRouteDefinition(routeDefinitionList);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    @Override
    public Flux<RouteDefinition> getRouteDefinitions() {
        Map<String, RouteDefinition> routesSafeCopy = new LinkedHashMap<>(routes);
        return Flux.fromIterable(routesSafeCopy.values());
    }

    @Override
    public Mono<Void> save(Mono<RouteDefinition> route) {
        route.flatMap(
            r -> {
                if (ObjectUtils.isEmpty(r.getId())) {
                    return Mono.error(new IllegalArgumentException("id may not be empty"));
                }
                routes.put(r.getId(), r);
                return Mono.empty();
            });

        return Mono.empty();
    }

    private void save(RouteDefinition route) {
        routes.put(route.getId(), route);
    }

    @Override
    public Mono<Void> delete(Mono<String> routeId) {
        return routeId.flatMap(
            id -> {
                if (routes.containsKey(id)) {
                    routes.remove(id);
                    return Mono.empty();
                }
                return Mono.defer(
                    () -> Mono.error(new NotFoundException("RouteDefinition not found: " + routeId)));
            });
    }

    private void delete(String routeId) {
        routes.remove(routeId);
    }

    private void updateRouteDefinition(List<RouteDefinition> routeDefinitions) {
        Map<String, RouteDefinition> updateRoutedMap =
            routeDefinitions.stream()
                .collect(Collectors.toMap(RouteDefinition::getId, Function.identity(), (p, q) -> q));
        for (Entry<String, RouteDefinition> entry : routes.entrySet()) {
            if (updateRoutedMap.containsKey(entry.getKey())) {
                this.save(updateRoutedMap.get(entry.getKey()));
            } else {
                this.delete(entry.getKey());
            }
        }

        for (Entry<String, RouteDefinition> entry : updateRoutedMap.entrySet()) {
            if (!routes.containsKey(entry.getKey())) {
                this.save(entry.getValue());
            }
        }
    }
}
