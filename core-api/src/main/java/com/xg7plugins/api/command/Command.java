package com.xg7plugins.api.command;

public interface Command {
    default boolean shouldRegister() {
        return true;
    }
}
