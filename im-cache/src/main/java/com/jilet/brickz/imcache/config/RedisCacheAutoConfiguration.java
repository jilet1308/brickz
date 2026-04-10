package com.jilet.brickz.imcache.config;

import com.jilet.brickz.imcache.service.RedisCacheService;
import com.jilet.brickz.imcache.service.SpringRedisCacheService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.core.StringRedisTemplate;

@AutoConfiguration
@ConditionalOnClass(StringRedisTemplate.class)
public class RedisCacheAutoConfiguration {

    @Bean
    @ConditionalOnBean(StringRedisTemplate.class)
    @ConditionalOnMissingBean(RedisCacheService.class)
    public RedisCacheService redisCacheService(StringRedisTemplate redisTemplate) {
        return new SpringRedisCacheService(redisTemplate);
    }
}

