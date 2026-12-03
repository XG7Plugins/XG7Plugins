package com.xg7plugins.api.actor;

import com.xg7plugins.api.text.Text;

import java.util.UUID;

public interface PlatformPlayer extends CommandActor {

    UUID getUniqueId();
    String getLocale();

    @Override
    <T> T getHandle();

    void sendActionBar(Text text);
    void sendTitle(Text title, Text subtitle, int fadeIn, int stay, int fadeOut);

}