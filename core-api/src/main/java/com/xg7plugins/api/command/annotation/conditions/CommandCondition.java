package com.xg7plugins.api.command.annotation.conditions;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.ANNOTATION_TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface CommandCondition {
    Class<? extends com.xg7plugins.api.command.condition.CommandCondition> value();
}
