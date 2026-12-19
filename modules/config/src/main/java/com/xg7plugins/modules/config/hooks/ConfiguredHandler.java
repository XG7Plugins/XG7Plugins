package com.xg7plugins.modules.config.hooks;

import com.xg7plugins.modules.config.command.ConfigValueCheck;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ConfiguredHandler {

    boolean runOnlyOnEnabledWorlds() default false;
    boolean runOnlyOnEnabledRegions() default false;

    ConfigValueCheck value() default @ConfigValueCheck(
            configName = "",
            path = ""
    );

}
