package com.xg7plugins.modules.config.core;

import com.xg7plugins.modules.cache.RedisConfig;
import com.xg7plugins.modules.config.bind.ConfigBind;
import com.xg7plugins.modules.config.bind.RequiresRestart;

@ConfigBind(file = "core/core", path = "redis")
@RequiresRestart(message = "Redis connection settings require a server restart")
public class RedisConfigBind {

    public static boolean ENABLED = false;

    public static String HOST = "localhost";
    public static int PORT = 6379;

    public static boolean USER_AUTH_ENABLED = false;
    public static String USERNAME = "";
    public static String PASSWORD = "";

    public static int DATABASE = 0;
    public static boolean SSL = false;

    public static String KEY_PREFIX = "xg7plugins:";
    public static boolean CACHE_EXPIRES = true;

    public static int MIN_IDLE_CONNECTIONS = 10;
    public static int MAX_IDLE_CONNECTIONS = 50;
    public static int MAX_CONNECTIONS = 100;

    public static long MAX_WAIT_TIME = 10_000L;
    public static int TIMEOUT_MILLIS = 3000;

    public static RedisConfig toRedisConfig() {
        if (!ENABLED) {
            return RedisConfig.disabled();
        }

        return RedisConfig.builder()
                .enabled(ENABLED)
                .host(HOST)
                .port(PORT)
                .userAuthEnabled(USER_AUTH_ENABLED)
                .username(USERNAME)
                .password(PASSWORD)
                .database(DATABASE)
                .ssl(SSL)
                .keyPrefix(KEY_PREFIX)
                .cacheExpires(CACHE_EXPIRES)
                .minIdleConnections(MIN_IDLE_CONNECTIONS)
                .maxIdleConnections(MAX_IDLE_CONNECTIONS)
                .maxConnections(MAX_CONNECTIONS)
                .maxWaitTime(MAX_WAIT_TIME)
                .timeoutMillis(TIMEOUT_MILLIS)
                .build();
    }
}