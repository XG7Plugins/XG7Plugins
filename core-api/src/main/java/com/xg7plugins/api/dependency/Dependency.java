package com.xg7plugins.api.dependency;

import com.xg7plugins.api.server.MinecraftVersion;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.function.Predicate;

@Getter
@AllArgsConstructor
public abstract class Dependency {

    private final String id;
    private final String downloadUrl;
    private final boolean required;
    private final Predicate<MinecraftVersion> versionCondition;

    public boolean appliesTo(MinecraftVersion version) {
        return versionCondition == null || version == null || versionCondition.test(version);
    }

    public static PluginDependency plugin(String id, boolean required) {
        return PluginDependency.of(id, required);
    }

    public static PluginDependency plugin(String id, String downloadUrl, boolean required) {
        return PluginDependency.of(id, downloadUrl, required);
    }

    public static PluginDependency plugin(String id, String downloadUrl, boolean required,
                                          Predicate<MinecraftVersion> versionCondition) {
        return PluginDependency.of(id, downloadUrl, required, versionCondition);
    }

    public static LibraryDependency library(String id, String downloadUrl, String testClass, boolean required) {
        return LibraryDependency.ofClass(id, downloadUrl, testClass, required);
    }

    public static LibraryDependency library(String id, String downloadUrl, boolean required,
                                            Predicate<MinecraftVersion> versionCondition) {
        return LibraryDependency.ofVersion(id, downloadUrl, required, versionCondition);
    }

    public static LibraryDependency library(String id, String downloadUrl, String testClass, boolean required,
                                            Predicate<MinecraftVersion> versionCondition) {
        return LibraryDependency.of(id, downloadUrl, testClass, required, versionCondition);
    }
}