package com.xg7plugins.modules.config.typeadapter;

import com.xg7plugins.modules.config.file.ConfigSection;

/**
 * An adapter interface for converting configuration sections into typed objects.
 *
 * @param <T> The type of object that will be created from the configuration data
 */
public interface ConfigTypeAdapter<T> {

    /**
     * Creates an instance of type T from the provided configuration.
     *
     * @param config       The configuration object containing the data
     * @param path         The path where the data is located in the configuration
     * @param optionalArgs Optional arguments that may be needed during the conversion
     * @return An instance of type T created from the configuration data
     */
    T fromConfig(ConfigSection config, String path, Object... optionalArgs);

    /**
     * Gets the target class type that this adapter converts to.
     *
     * @return The Class object representing the target type T
     */
    Class<T> getTargetType();
}
