package com.xg7plugins.api.command.annotation;


import com.xg7plugins.api.command.SubCommand;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface CommandInfo {

    String id();
    String description() default "";
    String permission() default "";
    String[] aliases() default {};

    boolean isAsync() default false;

    Class<SubCommand>[] subcommands() default {};

}
