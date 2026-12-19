package com.xg7plugins.modules.database;

import com.xg7plugins.api.utils.time.Time;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class DatabasePoolConfig {

    @Builder.Default
    Time cacheExpires = Time.minutes(30);

    @Builder.Default
    Time connectionTimeout = Time.seconds(10);

    @Builder.Default
    Time idleTimeout = Time.minutes(10);

    @Builder.Default
    Time keepAliveTime = Time.minutes(10);

    @Builder.Default
    int maxPoolSize = 10;

    @Builder.Default
    int minIdle = 5;

    @Builder.Default
    boolean autoCommit = false;

    @Builder.Default
    String connectionTestQuery = "SELECT 1";

    public static DatabasePoolConfig defaults() {
        return DatabasePoolConfig.builder().build();
    }
}
