package com.fitnexa.utils;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

import reactor.core.publisher.Mono;

@Component
public class ResponseUtils {

    @Autowired
    private MessageSource messageSource;

    public Mono<Void> responseFalseMsg(ServerHttpResponse response, String code) {
        HttpHeaders responseHeaders = response.getHeaders();
        if (responseHeaders != null) {
            responseHeaders.setContentType(MediaType.APPLICATION_JSON);
            responseHeaders.set("Content-Type", "application/json;charset=UTF-8");
        }
        JSONObject json = new JSONObject();
        json.put("code", code);
        json.put("msg", getMessage(code));

        DataBuffer buffer = response.bufferFactory().wrap(json.toString().getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    public String getMessage(String code) {
        return (messageSource.getMessage(code, new Object[]{}, LocaleContextHolder.getLocale()));
    }

}
