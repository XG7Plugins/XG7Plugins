package com.xg7plugins.modules.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.google.gson.Gson;
import com.xg7plugins.api.module.Module;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPoolConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CacheModuleTest {

    @Test
    void implementsCoreModuleContract() {
        CacheModule module = new CacheModule();
        assertTrue(module instanceof Module);
        assertEquals("cache", module.getId());
    }

    @Test
    void caffeineAndRedisApisAreAvailable() {
        Cache<String, String> cache = Caffeine.newBuilder().maximumSize(10).build();
        cache.put("ping", "pong");
        assertEquals("pong", cache.getIfPresent("ping"));

        JedisPoolConfig poolConfig = new JedisPoolConfig();
        assertNotNull(poolConfig);

        Gson gson = new Gson();
        assertEquals("\"pong\"", gson.toJson("pong"));
    }
}
