package com.xg7plugins.api.command.annotation.conditions;

import com.xg7plugins.api.command.annotation.CommandCondition;
import com.xg7plugins.api.command.conditions.ActorCondition;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@CommandCondition(ActorCondition.class)
public @interface OnlyPlayer {

}
