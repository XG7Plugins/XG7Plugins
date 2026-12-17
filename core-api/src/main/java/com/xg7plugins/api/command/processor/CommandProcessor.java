package com.xg7plugins.api.command.processor;

public interface CommandProcessor {

    default void preRun(CommandExecutionContext context) {
    }

    default void postRun(CommandExecutionContext context, Object result) {
    }
}
