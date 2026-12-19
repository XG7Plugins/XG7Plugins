package com.xg7plugins.api.server;

import java.util.function.Consumer;

public interface NetworkMessenger {

    void publish(String channel, String payload);
    void subscribe(String channel, Consumer<String> listener);
    void unsubscribe(String channel);

    boolean isAvailable();

    default void shutdown() {}

    static NetworkMessenger noOp() {
        return new NetworkMessenger() {
            @Override
            public void publish(String channel, String payload) {}

            @Override
            public void subscribe(String channel, Consumer<String> listener) {}

            @Override
            public void unsubscribe(String channel) {}

            @Override
            public boolean isAvailable() {
                return false;
            }
        };
    }
}