package com.xg7plugins.api.text.sender;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.text.sender.impl.ChatSender;

public interface TextSender {

    String getID();

    void send(CommandActor actor, Text text);

    default boolean needArgs() {
        return false;
    }

    static ChatSender defaultSender() {
        return new ChatSender();
    }
}