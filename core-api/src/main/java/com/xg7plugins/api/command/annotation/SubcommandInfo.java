package com.xg7plugins.api.command.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
public @interface SubcommandInfo {

    String value();
    String description();
    String permission();

    boolean isAsync() default false;

}
