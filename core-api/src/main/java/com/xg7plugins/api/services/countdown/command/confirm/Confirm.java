package com.xg7plugins.api.services.countdown.command.confirm;

import com.xg7plugins.api.command.annotation.hooks.CommandRegistrationHookLink;
import com.xg7plugins.api.command.annotation.processors.CommandProcessorLink;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@CommandRegistrationHookLink(ConfirmHook.class)
@CommandProcessorLink(ConfirmProcessor.class)
public @interface Confirm {

    String confirmSubcommand() default "confirm";
    String cancelSubcommand() default "cancel";

    boolean autoGenerateMethods() default true;

}
