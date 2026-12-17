package com.xg7plugins.api.services.countdown.command.warmup;

import com.xg7plugins.api.command.annotation.processors.CommandProcessorLink;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@CommandProcessorLink(WarmupProcessor.class)
public @interface Warmup {
}
