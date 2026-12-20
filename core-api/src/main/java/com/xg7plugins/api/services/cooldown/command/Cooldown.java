package com.xg7plugins.api.services.cooldown.command;

import com.xg7plugins.api.command.annotation.conditions.CommandExecutionConditionLink;
import com.xg7plugins.api.command.annotation.processors.CommandProcessorLink;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@CommandExecutionConditionLink(CooldownCondition.class)
@CommandProcessorLink(CooldownProcessor.class)
public @interface Cooldown {
    String value() default "";
    String duration() default "3000ms";
    String message() default "command-cooldown";

}
