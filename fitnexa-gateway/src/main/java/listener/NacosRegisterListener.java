package com.fitnexa.listener;

import static org.springframework.cloud.loadbalancer.core.CachingServiceInstanceListSupplier.SERVICE_INSTANCE_CACHE_NAME;

import com.alibaba.cloud.nacos.registry.NacosAutoServiceRegistration;
import com.alibaba.cloud.nacos.registry.NacosRegistration;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.client.naming.event.InstancesChangeEvent;
import com.alibaba.nacos.common.notify.NotifyCenter;
import com.alibaba.nacos.common.notify.listener.Subscriber;
import com.alibaba.nacos.common.utils.JacksonUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cache.Cache;
import org.springframework.cloud.loadbalancer.cache.LoadBalancerCacheManager;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class NacosRegisterListener {

    @Autowired
    private NacosRegistration nacosRegistration;

    @Autowired
    private NacosAutoServiceRegistration nacosAutoServiceRegistration;

    @Autowired
    private NacosInstancesChangeEventListener nacosInstancesChangeEventListener;


    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        if (nacosRegistration.isRegisterEnabled()) {
            return;
        }
        nacosRegistration.getNacosDiscoveryProperties().setRegisterEnabled(true);
        nacosAutoServiceRegistration.start();
    }

    @PostConstruct
    public void init() throws NacosException {
        //nacosServiceDiscoveryListener();
    }

    public void nacosServiceDiscoveryListener() {
        NotifyCenter.registerSubscriber(nacosInstancesChangeEventListener);
    }

    @Component
    public static class NacosInstancesChangeEventListener extends Subscriber<InstancesChangeEvent> {
        private static final Logger logger = LoggerFactory.getLogger(NacosInstancesChangeEventListener.class);

        @Resource
        private LoadBalancerCacheManager defaultLoadBalancerCacheManager;

        @Override
        public void onEvent(InstancesChangeEvent event) {
            logger.info("Spring Gateway 接收实例刷新事件：{}, 开始刷新缓存", JacksonUtils.toJson(event));
            Cache cache = defaultLoadBalancerCacheManager.getCache(SERVICE_INSTANCE_CACHE_NAME);
            if (cache != null) {
                cache.evictIfPresent(event.getServiceName());
            }

            logger.info("Spring Gateway 实例刷新完成");
        }

        @Override
        public Class<? extends com.alibaba.nacos.common.notify.Event> subscribeType() {
            return InstancesChangeEvent.class;
        }
    }
}
