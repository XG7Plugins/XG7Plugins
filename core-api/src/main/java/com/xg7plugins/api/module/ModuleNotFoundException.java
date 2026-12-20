package com.xg7plugins.api.module;

import java.util.function.Supplier;

public class ModuleNotFoundException extends RuntimeException {
    public ModuleNotFoundException(String name) {
        super("Required module not enabled: " + name);
    }
}
