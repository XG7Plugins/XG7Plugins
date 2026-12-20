package com.xg7plugins.api.command.annotation.conditions;

import com.xg7plugins.api.command.condition.impl.ActorCondition;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@CommandExecutionConditionLink(ActorCondition.class)
public @interface OnlyPlayer {

}
