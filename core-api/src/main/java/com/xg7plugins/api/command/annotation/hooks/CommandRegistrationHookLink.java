package com.xg7plugins.api.command.annotation.hooks;

import com.xg7plugins.api.command.node.CommandRegistrationHook;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.ANNOTATION_TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface CommandRegistrationHookLink {
    Class<? extends CommandRegistrationHook> value();
}
