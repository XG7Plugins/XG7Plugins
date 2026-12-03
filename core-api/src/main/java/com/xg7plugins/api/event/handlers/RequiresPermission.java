package com.xg7plugins.api.event.handlers;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresPermission {

    String value();

    String messageValue() default "";

}
