package com.xg7plugins.api.dependency;

import com.xg7plugins.api.server.MinecraftVersion;
import lombok.Getter;

import java.util.function.Predicate;

@Getter
public class LibraryDependency extends Dependency {

    private final String testClass;

    public LibraryDependency(String id, String downloadUrl, boolean required, String testClass, Predicate<MinecraftVersion> versionCondition) {
        super(id, downloadUrl, required, versionCondition);
        this.testClass = testClass;
    }

    public static LibraryDependency ofClass(String id, String downloadUrl, String testClass, boolean required) {
        return new LibraryDependency(id, downloadUrl, required, testClass, null);
    }

    public static LibraryDependency ofVersion(String id, String downloadUrl, boolean required, Predicate<MinecraftVersion> versionCondition) {
        return new LibraryDependency(id, downloadUrl, required, null, versionCondition);
    }

    public static LibraryDependency of(String id, String downloadUrl, String testClass, boolean required,
                                       Predicate<MinecraftVersion> versionCondition) {
        return new LibraryDependency(id, downloadUrl, required, testClass, versionCondition);
    }

}
