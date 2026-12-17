package com.xg7plugins.api.module;

public class ModuleNotFoundException extends RuntimeException {
    public ModuleNotFoundException(String name) {
        super("Required module not enabled: " + name);
    }
}
