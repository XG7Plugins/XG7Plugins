package com.xg7plugins.modules.cache;

import com.xg7plugins.api.utils.time.Time;
import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

@Value
@Builder
public class CacheOptions {

    @NonNull
    Time expireTime;

    @Builder.Default
    boolean expireAfterWrite = false;

    @Builder.Default
    boolean localOnly = false;

}
