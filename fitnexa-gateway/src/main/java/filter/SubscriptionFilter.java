package com.fitnexa.filter;

import static com.fitnexa.constant.UserConstant.API_TOO_MANY_REQUEST;
import static com.fitnexa.constant.UserConstant.AUTHORIZE_TOKEN;
import static com.fitnexa.constant.UserConstant.FORBID_ACCESS;
import static com.fitnexa.constant.UserConstant.TOKEN_ERROR;
import static com.fitnexa.constant.UserConstant.TOTAL_LIMIT;
import static com.fitnexa.constant.UserConstant.USED_COUNT;

import com.fitnexa.config.SubsriptionPathConfig;
import com.fitnexa.constant.SubscriptionConstant;
import com.fitnexa.redis.RedisCache;
import com.fitnexa.utils.EncryptionUtils;
import com.fitnexa.utils.ResponseUtils;

import org.reactivestreams.Publisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class SubscriptionFilter implements GlobalFilter, Ordered {

    @Autowired
    private ResponseUtils responseUtils;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private SubsriptionPathConfig subsriptionPathConfig;

    AntPathMatcher antPathMatcher = new AntPathMatcher();


    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        ServerHttpRequest request = exchange.getRequest();
        HttpHeaders headers = request.getHeaders();
        String userToken = headers.getFirst(AUTHORIZE_TOKEN);
        ServerHttpResponse response = exchange.getResponse();

        if (path.contains("/internal/") || path.contains("/actuator/shutdown")
                || (path.contains("/api/app/version") && !path.equals("/api/app/version/latest"))) {
            throw new RuntimeException("warning: userToken:" + userToken + "Internal path:" + path + " is not allowed");
        }

        if (userToken == null) {
            // white list
            return chain.filter(exchange);
        }
        String data = EncryptionUtils.decryptUserToken(userToken);
        log.info("path: {}, user data {}", path, data);
        if (data == null) {
            log.error("token {} decryption error", userToken);
            return responseUtils.responseFalseMsg(response, TOKEN_ERROR);
        }
        String[] array = data.split("_");
        String userId = array[0];

        if (redisCache.hasKey(SubscriptionConstant.SUBSCRIPTION_PREFIX + userId)) {
            return chain.filter(exchange);
        }
        log.warn("user {} was not in subscription", userId);
        boolean flag = subsriptionPathConfig.getForbids().stream()
                .filter(s -> Objects.requireNonNull(request.getMethod()).name().equals(s.getMethod()))
                .filter(s -> s.getStrictPath() != null)
                .flatMap(instance -> Arrays.stream(instance.getStrictPath().split(",")))
                .anyMatch(url -> antPathMatcher.match(url, path)
                        || antPathMatcher.match(url + "/", path));

        if (flag) {
            return responseUtils.responseFalseMsg(response, FORBID_ACCESS);
        }

        SubsriptionPathConfig.DailyLimit dailyLimit = getDailyLimit(request, path);

        if (checkDailyAccessLimit(request, dailyLimit, path, userId)) {
            return responseUtils.responseFalseMsg(response, API_TOO_MANY_REQUEST);
        }

        boolean isDailyLimit = getDailyLimit(request, path) != null;

        if (isDailyLimit) {

            ServerHttpResponseDecorator decoratedResponse =
                    new ServerHttpResponseDecorator(response) {
                        @Override
                        @SneakyThrows
                        public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                            Flux<? extends DataBuffer> fluxBody = (Flux<? extends DataBuffer>) body;

                            return super.writeWith(fluxBody.map(dataBuffer -> {

                                byte[] content = new byte[dataBuffer.readableByteCount()];
                                dataBuffer.read(content);
                                DataBufferUtils.release(dataBuffer);
                                String responseBody = new String(content, StandardCharsets.UTF_8);

                                if (responseBody.contains("\"code\":\"200\"")) {
                                    if (isDailyLimit) {
                                        updateDailyAccessLimit(request, dailyLimit, path, userId);
                                    } else {
                                        Set<String> pathSet = redisCache.getCacheSet(
                                                SubscriptionConstant.PATH_LIMIT + userId);
                                        if (pathSet == null) {
                                            pathSet = new HashSet<>();
                                        }
                                        pathSet.add(path);
                                        redisCache.setCacheSet(SubscriptionConstant.PATH_LIMIT + userId, pathSet);
                                    }
                                }
                                return exchange.getResponse().bufferFactory().wrap(content);
                            }));
                        }
                    };
            return chain.filter(exchange.mutate().response(decoratedResponse).build());
        }
        return chain.filter(exchange);
    }

    private boolean checkDailyAccessLimit(ServerHttpRequest request,
                                          SubsriptionPathConfig.DailyLimit dailyLimit, String path, String userId) {

        if (dailyLimit == null) {
            return false;
        }
        String redisKey = dailyAccessKey(request, path, userId);
        Map<String, Integer> dataMaps = redisCache.getCacheObject(redisKey);
        if (dataMaps == null) {
            return false;
        }
        Integer usedCount = dataMaps.get(USED_COUNT);
        if (usedCount == null) {
            usedCount = 0;
        }

        return usedCount >= dailyLimit.getCount();
    }

    private void updateDailyAccessLimit(ServerHttpRequest request, SubsriptionPathConfig.DailyLimit dailyLimit,
                                        String path, String userId) {
        String redisKey = dailyAccessKey(request, path, userId);
        Map<String, Integer> dataMaps = redisCache.getCacheObject(redisKey);
        Integer usedCount;
        if (dataMaps == null) {
            usedCount = 0;
        } else {
            usedCount = dataMaps.get(USED_COUNT);
        }
        Map<String, Integer> dataMap = new HashMap<>();
        dataMap.put(USED_COUNT, usedCount + 1);
        dataMap.put(TOTAL_LIMIT, dailyLimit.getCount());
        redisCache.setCacheObject(redisKey, dataMap, 1, TimeUnit.DAYS);
    }

    private String dailyAccessKey(ServerHttpRequest request, String path, String userId) {
        return String.format("daily:limit:%s:%s:%s:%s",
                userId,
                LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE),
                Objects.requireNonNull(request.getMethod()).name(),
                path);
    }


    private SubsriptionPathConfig.DailyLimit getDailyLimit(ServerHttpRequest request, String path) {
        return subsriptionPathConfig.getForbids().stream()
                .filter(s -> Objects.requireNonNull(request.getMethod()).name().equals(s.getMethod()))
                .filter(s -> s.getDailyLimits() != null)
                .flatMap(s -> s.getDailyLimits().stream())
                .filter(limit -> antPathMatcher.match(limit.getPath(), path))
                .findFirst()
                .orElse(null);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 2;
    }

}

