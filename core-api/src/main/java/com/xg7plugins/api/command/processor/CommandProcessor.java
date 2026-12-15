package com.xg7plugins.api.command.processor;

import com.xg7plugins.api.command.CommandState;

public interface CommandProcessor {

    default void preRun(CommandExecutionContext context) {
    }

    default void postRun(CommandExecutionContext context, CommandState result) {
    }
}
