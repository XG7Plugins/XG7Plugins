package com.xg7plugins.modules.config.hooks;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OnlyInEnabledWorlds {
    String configName() default "config";
    String path() default "enabled-worlds";
}
