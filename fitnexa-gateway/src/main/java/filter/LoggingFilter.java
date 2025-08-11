package com.fitnexa.filter;

import static com.fitnexa.constant.UserConstant.AUTHORIZE_TOKEN;

import org.reactivestreams.Publisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import lombok.SneakyThrows;

import reactor.core.publisher.Mono;

@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LoggingFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startTime = System.currentTimeMillis();
        ServerHttpRequest request = exchange.getRequest();
        HttpHeaders headers = request.getHeaders();
        String logToken = Optional.ofNullable(headers.getFirst(AUTHORIZE_TOKEN))
                .filter(token -> token.length() > 6)
                .map(token -> token.substring(0, 6))
                .orElse("");
        ServerHttpResponse response = exchange.getResponse();
        ServerHttpResponseDecorator serverHttpResponseDecorator =
            new ServerHttpResponseDecorator(response) {
                @Override
                @SneakyThrows
                public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {

                    ServerHttpRequest request = exchange.getRequest();
                    if (exchange.getRequest().getURI().getPath().contains("health/check")) {
                        return super.writeWith(body);
                    }
                    int status =
                        Optional.ofNullable(exchange.getResponse())
                            .map(ServerHttpResponse::getStatusCode)
                            .map(HttpStatus::value)
                            .orElse(502);
                    String logFormat = "log time: %s ip:%s %s \"%s %s %s %sms";
                    String message =
                        String.format(
                            logFormat,
                            LocalDateTime.now()
                                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")),
                            getClientIP(request),
                            logToken,
                            request.getMethod(),
                            request.getPath(),
                            status,
                            System.currentTimeMillis() - startTime);
                    log.info(message);
                    return super.writeWith(body);
                }
            };
        return chain.filter(exchange.mutate().response(serverHttpResponseDecorator).build());
    }

    private String getClientIP(ServerHttpRequest request) {
        HttpHeaders headers = request.getHeaders();
        String ip = headers.getFirst("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = headers.getFirst("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = headers.getFirst("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddress().getAddress().getHostAddress();
        }
        return ip;
    }

    @Override
    public int getOrder() {
        return HIGHEST_PRECEDENCE + 1;
    }
}
