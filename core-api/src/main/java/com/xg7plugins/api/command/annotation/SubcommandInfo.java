package com.xg7plugins.api.command.annotation;

import com.xg7plugins.api.command.SubCommand;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
public @interface SubcommandInfo {

    String value();
    String description() default "";
    String permission() default "";
    String[] aliases() default {};

    boolean isAsync() default false;

}
