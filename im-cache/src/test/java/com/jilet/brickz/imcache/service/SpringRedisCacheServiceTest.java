package com.jilet.brickz.imcache.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpringRedisCacheServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private SpringRedisCacheService service;

    @BeforeEach
    void setUp() {
        service = new SpringRedisCacheService(redisTemplate);
    }

    @Test
    void putWithTtl_skipsNonPositiveDuration() {
        service.putWithTtl("k", "v", Duration.ZERO);
        verify(redisTemplate, never()).opsForValue();
    }

    @Test
    void putWithTtl_setsValueWhenDurationPositive() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        service.putWithTtl("k", "v", Duration.ofMinutes(1));
        verify(valueOperations).set("k", "v", Duration.ofMinutes(1));
    }

    @Test
    void exists_returnsFalseWhenRedisReturnsNull() {
        when(redisTemplate.hasKey("k")).thenReturn(null);
        assertFalse(service.exists("k"));
    }

    @Test
    void exists_returnsTrueWhenKeyPresent() {
        when(redisTemplate.hasKey("k")).thenReturn(true);
        assertTrue(service.exists("k"));
    }

    @Test
    void deleteAll_returnsDeletedCount() {
        when(redisTemplate.delete(List.of("a", "b"))).thenReturn(2L);
        assertEquals(2L, service.deleteAll(List.of("a", "b")));
    }

    @Test
    void executeScript_delegatesToRedisTemplate() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setResultType(Long.class);

        when(redisTemplate.execute(script, List.of("key"), "arg1")).thenReturn(5L);

        Long result = service.executeScript(script, List.of("key"), "arg1");

        assertEquals(5L, result);
    }

    @Test
    void getExpire_delegatesToRedisTemplate() {
        when(redisTemplate.getExpire("k", TimeUnit.SECONDS)).thenReturn(30L);
        assertEquals(30L, service.getExpire("k", TimeUnit.SECONDS));
    }
}




