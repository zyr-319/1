package com.fitnexa.config;

import static com.fitnexa.constant.UserConstant.AI_TOO_MANY_REQUEST;
import static com.fitnexa.constant.UserConstant.DEFAULT_TOO_MANY_REQUEST;

import com.fitnexa.utils.ResponseUtils;

import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.GatewayCallbackManager;
import com.alibaba.csp.sentinel.slots.block.BlockException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebExchange;

import java.util.Map;
import java.util.HashMap;

import reactor.core.publisher.Mono;




@Configuration
public class CustomGatewayBlockExceptionHandler {

    @Autowired
    private ResponseUtils responseUtils;

    @Value("${fitnexa.sentinel.ai-urls}")
    private String aiUrls;

    public CustomGatewayBlockExceptionHandler() {
        GatewayCallbackManager.setBlockHandler(new BlockRequestHandler() {
            @Override
            public Mono<ServerResponse> handleRequest(ServerWebExchange serverWebExchange, Throwable throwable) {

                String requestPath = serverWebExchange.getRequest().getPath().value();
                Map<String, Object> responseBody = new HashMap<>();
                responseBody.put("code", DEFAULT_TOO_MANY_REQUEST);

                if (throwable instanceof BlockException && aiUrls.contains(requestPath)) {
                    responseBody.put("msg", responseUtils.getMessage(AI_TOO_MANY_REQUEST));
                    return ServerResponse.status(HttpStatus.TOO_MANY_REQUESTS)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(BodyInserters.fromValue(responseBody));
                }
                responseBody.put("msg", responseUtils.getMessage(DEFAULT_TOO_MANY_REQUEST));
                return ServerResponse.status(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(BodyInserters.fromValue(responseBody));

            }
        });
    }
}
