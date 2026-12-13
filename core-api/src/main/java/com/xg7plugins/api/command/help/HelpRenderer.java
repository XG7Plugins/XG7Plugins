package com.xg7plugins.api.command.help;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.node.CommandNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public interface HelpRenderer {

    default List<HelpCondition> getConditions() {
        return new ArrayList<>();
    }

    default void addCondition(HelpCondition condition) {
        getConditions().add(condition);
    }
    default void addConditions(HelpCondition... conditions) {
        getConditions().addAll(Arrays.asList(conditions));
    }

    String getID();
    int getPriority();

    void render(CommandActor actor, CommandNode node, int page);

    default boolean matchConditions(CommandActor actor) {
        return getConditions().stream().allMatch(c -> c.canRenderFor(actor));
    }

}
