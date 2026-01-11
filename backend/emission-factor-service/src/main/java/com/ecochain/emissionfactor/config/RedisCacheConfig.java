package com.ecochain.emissionfactor.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableCaching
public class RedisCacheConfig {

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory redisConnectionFactory) {
        
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofHours(24))
            .serializeKeysWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new GenericJackson2JsonRedisSerializer()))
            .disableCachingNullValues();

        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
        
        cacheConfigurations.put("emissionFactors", defaultConfig
            .entryTtl(Duration.ofHours(24))
            .prefixCacheNameWith("emission-factor:"));

        cacheConfigurations.put("emissionFactors:category", defaultConfig
            .entryTtl(Duration.ofHours(48))
            .prefixCacheNameWith("emission-factor:category:"));

        cacheConfigurations.put("emissionFactors:search", defaultConfig
            .entryTtl(Duration.ofHours(12))
            .prefixCacheNameWith("emission-factor:search:"));

        cacheConfigurations.put("emissionFactors:valid_date", defaultConfig
            .entryTtl(Duration.ofHours(12))
            .prefixCacheNameWith("emission-factor:valid_date:"));

        cacheConfigurations.put("emissionFactors:source", defaultConfig
            .entryTtl(Duration.ofHours(48))
            .prefixCacheNameWith("emission-factor:source:"));

        return RedisCacheManager.builder(redisConnectionFactory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(cacheConfigurations)
            .transactionAware()
            .build();
    }
}