package com.xg7plugins.api.command.annotation.processors;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.ANNOTATION_TYPE, ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface CommandNodeProcessorLink {
    Class<? extends com.xg7plugins.api.command.node.CommandNodeProcessor> value();
}
