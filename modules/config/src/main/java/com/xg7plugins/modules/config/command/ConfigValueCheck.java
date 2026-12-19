package com.xg7plugins.modules.config.command;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.FIELD, ElementType.METHOD })
public @interface ConfigValueCheck {

    /**
     * The name of the configuration where this boolean value is stored.
     *
     * @return The configuration name
     */
    String configName();

    /**
     * The path to the boolean value in the configuration.
     *
     * @return The configuration path
     */
    String path();

    String equalsValue() default "true";
}
