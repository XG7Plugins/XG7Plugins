package com.xg7plugins.api.dependency;

import java.io.File;
import java.util.Optional;

public interface PlatformPluginHandler {

    Optional<File> getPluginsFolder();

    boolean loadNativePlugin(File jarFile);
    void enableNativePlugin(Object handle);
    void disableNativePlugin(Object handle);
    boolean isNativePluginLoaded(String id);
    boolean loadLibrary(File jarFile);

}
