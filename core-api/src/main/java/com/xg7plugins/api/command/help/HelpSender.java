package com.xg7plugins.api.command.help;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.help.impl.ChatHelpSender;
import com.xg7plugins.api.command.node.CommandNode;

import java.util.*;

public class HelpSender {

    private final Map<String, HelpRenderer> renderers = new HashMap<>();
    private final Set<HelpRenderer> sortedRenderers = new TreeSet<>(
            Comparator.comparingInt(HelpRenderer::getPriority)
                    .thenComparing(HelpRenderer::getID)
    );

    private final ChatHelpSender defaultSender = new ChatHelpSender();

    public void register(HelpRenderer renderer, HelpCondition... conditions) {
        renderer.addConditions(conditions);

        HelpRenderer previous = renderers.put(renderer.getID(), renderer);
        if (previous != null) sortedRenderers.remove(previous);

        sortedRenderers.add(renderer);
    }

    public void addCondition(String rendererID, HelpCondition condition) {
        HelpRenderer renderer = renderers.get(rendererID);
        if (renderer == null) throw new NullPointerException("Renderer with ID: " + rendererID + " doesn't exist!");

        renderer.addCondition(condition);
    }

    public void addConditions(String rendererID, HelpCondition... conditions) {
        HelpRenderer renderer = renderers.get(rendererID);
        if (renderer == null) throw new NullPointerException("Renderer with ID: " + rendererID + " doesn't exist!");

        renderer.addConditions(conditions);
    }

    public void sendHelp(CommandActor actor, CommandNode node, int page) {
        HelpRenderer renderer = sortedRenderers.stream()
                .filter(r -> r.matchConditions(actor))
                .findFirst()
                .orElse(defaultSender);

        renderer.render(actor, node, page);
    }

    public CommandState sendHelp(CommandActor actor, CommandNode rootNode, String query) {
        if (query == null || query.trim().isEmpty() || query.trim().equalsIgnoreCase("0")) {
            sendHelp(actor, rootNode, 1);
            return CommandState.FINE;
        }

        String[] tokens = query.trim().split("\\s+");
        int page = 1;
        int pathEndIndex = tokens.length;

        Integer parsedPage = tryParsePage(tokens[tokens.length - 1]);
        if (parsedPage != null) {
            page = Math.max(1, parsedPage);
            pathEndIndex--;
        }

        CommandNode current = rootNode;
        for (int i = 0; i < pathEndIndex; i++) {
            Optional<CommandNode> next = current.getChild(tokens[i]);
            if (!next.isPresent()) {
                return CommandState.error("command-not-found");
            }
            current = next.get();
        }

        sendHelp(actor, current, page);
        return CommandState.FINE;
    }

    public void sendInitialPage(CommandActor actor) {
        sendHelp(actor, null, 0);
    }

    public void sendHelp(CommandActor actor, CommandNode rootNode) {
        sendHelp(actor, rootNode, 1);
    }

    private Integer tryParsePage(String token) {
        try {
            return Integer.parseInt(token);
        } catch (NumberFormatException e) {
            return null;
        }
    }

}
