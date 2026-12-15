package com.xg7plugins.api.scheduler;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Scheduled {

    String id();
    String delay() default "0";
    String period();
    boolean async() default false;
    String executor() default "";
    boolean autoStart() default true;
    boolean isNative() default true;

}
