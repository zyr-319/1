package com.fitnexa.filter;

import static com.fitnexa.constant.UserConstant.AUTHORIZE_TOKEN;
import static com.fitnexa.constant.UserConstant.TOKEN_ERROR;

import com.fitnexa.redis.RedisCache;
import com.fitnexa.utils.ResponseUtils;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class UserTokenGatewayFilterFactory extends AbstractGatewayFilterFactory<UserTokenGatewayFilterFactory.Config> {

    private static final Log logger = LogFactory.getLog(UserTokenGatewayFilterFactory.class);

    @Autowired
    private ResponseUtils responseUtils;


    @Value("${fitnexa.token.expire-time}")
    private long expireTime;


    @Autowired
    public RedisCache redisCache;

    public UserTokenGatewayFilterFactory() {
        super(Config.class);
        logger.info("Loaded GatewayFilterFactory [UserToken]");
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return Arrays.asList("enabled");
    }

    @Override
    public GatewayFilter apply(UserTokenGatewayFilterFactory.Config config) {
        return (exchange, chain) -> {
            if (!config.isEnabled()) {
                return chain.filter(exchange);
            }
            ServerHttpRequest request = exchange.getRequest();
            HttpHeaders headers = request.getHeaders();
            String userToken = headers.getFirst(AUTHORIZE_TOKEN);

            ServerHttpResponse response = exchange.getResponse();
            // System.err.println("redisCache token: "+redisCache.getCacheObject("key123456test"));
            if (userToken == null || userToken.trim().isEmpty()) {
                logger.error("token not exist.");
                return responseUtils.responseFalseMsg(response, TOKEN_ERROR);
            } else {
                if (!redisCache.hasKey(userToken)) {
                    logger.error("token " + userToken + " not in redis");
                    return responseUtils.responseFalseMsg(response, TOKEN_ERROR);
                } else {
                    redisCache.expire(userToken, expireTime, TimeUnit.MINUTES);
                }
            }
            return chain.filter(exchange);
        };
    }

    public static class Config {
        // 控制是否开启认证
        private boolean enabled;

        public Config() {
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }


}
