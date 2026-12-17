package com.xg7plugins.modules.cache;

import com.xg7plugins.api.utils.time.Time;
import lombok.Value;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class RedisConfig {

    @Builder.Default
    boolean enabled = false;

    @Builder.Default
    String host = "localhost";

    @Builder.Default
    int port = 6379;

    @Builder.Default
    boolean userAuthEnabled = false;

    @Builder.Default
    String username = "";

    @Builder.Default
    String password = "";

    @Builder.Default
    int database = 0;

    @Builder.Default
    boolean ssl = false;

    @Builder.Default
    String keyPrefix = "xg7plugins:";

    @Builder.Default
    boolean cacheExpires = true;

    @Builder.Default
    int minIdleConnections = 10;

    @Builder.Default
    int maxIdleConnections = 50;

    @Builder.Default
    int maxConnections = 100;

    @Builder.Default
    long maxWaitTime = 10_000; // ou long maxWaitTimeMillis = 10_000L;

    @Builder.Default
    int timeoutMillis = 3000;

    public static RedisConfig disabled() {
        return RedisConfig.builder().enabled(false).build();
    }

    public boolean isValid() {
        return enabled && host != null && !host.trim().isEmpty() && port > 0;
    }
}
