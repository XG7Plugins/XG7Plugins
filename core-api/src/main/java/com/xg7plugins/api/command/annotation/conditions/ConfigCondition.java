package com.xg7plugins.api.command.annotation.conditions;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// @CommandNodeProcessorLink
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ConfigCondition {

    boolean runOnlyOnEnabledWorlds() default false;
    boolean runOnlyOnEnabledRegions() default false;

    String configName() default "";
    String enabledPath() default "";


}
