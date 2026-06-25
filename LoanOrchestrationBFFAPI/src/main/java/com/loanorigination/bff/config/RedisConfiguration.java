package com.loanorigination.bff.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Reactive Redis configuration.
 *
 * Key serialization  : StringRedisSerializer   (human-readable keys)
 * Value serialization: GenericJackson2JsonRedisSerializer with a dedicated
 *                      ObjectMapper that includes Java-time support and embeds
 *                      the class name in JSON so deserialisation is type-safe.
 *
 * Spring Boot auto-configures the ReactiveRedisConnectionFactory (Lettuce) from
 * spring.data.redis.* properties, so we only need to declare the template here.
 */
@Configuration
public class RedisConfiguration {

    @Bean
    public ReactiveRedisTemplate<String, Object> reactiveRedisTemplate(
            ReactiveRedisConnectionFactory connectionFactory) {

        ObjectMapper redisObjectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                // Embed the concrete class name so we can deserialise back to the
                // original type without needing explicit type tokens everywhere.
                .activateDefaultTyping(
                        LaissezFaireSubTypeValidator.instance,
                        ObjectMapper.DefaultTyping.NON_FINAL,
                        JsonTypeInfo.As.PROPERTY
                );

        GenericJackson2JsonRedisSerializer valueSerializer =
                new GenericJackson2JsonRedisSerializer(redisObjectMapper);

        StringRedisSerializer keySerializer = new StringRedisSerializer();

        RedisSerializationContext<String, Object> context =
                RedisSerializationContext.<String, Object>newSerializationContext(valueSerializer)
                        .key(keySerializer)
                        .hashKey(keySerializer)
                        .build();

        return new ReactiveRedisTemplate<>(connectionFactory, context);
    }
}

