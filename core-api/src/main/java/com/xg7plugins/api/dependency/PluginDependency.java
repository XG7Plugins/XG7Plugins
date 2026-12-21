package com.xg7plugins.api.dependency;

import com.xg7plugins.api.server.MinecraftVersion;

import java.util.function.Predicate;

public class PluginDependency extends Dependency {

    public PluginDependency(String id, String downloadUrl, boolean required,
                            Predicate<MinecraftVersion> versionCondition) {
        super(id, downloadUrl, required, versionCondition);
    }

    public static PluginDependency of(String id, boolean required) {
        return new PluginDependency(id, null, required, null);
    }

    public static PluginDependency of(String id, String downloadUrl, boolean required) {
        return new PluginDependency(id, downloadUrl, required, null);
    }

    public static PluginDependency of(String id, String downloadUrl, boolean required,
                                      Predicate<MinecraftVersion> versionCondition) {
        return new PluginDependency(id, downloadUrl, required, versionCondition);
    }
}