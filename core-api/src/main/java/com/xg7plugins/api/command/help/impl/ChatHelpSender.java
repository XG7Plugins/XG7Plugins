package com.xg7plugins.api.command.help.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.help.HelpRenderer;
import com.xg7plugins.api.command.help.impl.chat.CommandHelp;
import com.xg7plugins.api.command.help.impl.chat.HelpChatPage;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.PluginMetadata;
import com.xg7plugins.api.text.Text;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default chat-based {@link HelpRenderer} built on {@link HelpChatPage} and Adventure {@link Text}.
 */
public class ChatHelpSender implements HelpRenderer {

    protected static final String DIVIDER = "&m-&9&m-&6&m------------------&e*&6&m------------------&9&m-&f&m-";

    private final Map<String, HelpChatPage> pages = new LinkedHashMap<>();

    public ChatHelpSender() {
    }

    public ChatHelpSender(HelpChatPage indexPage) {
        if (indexPage != null) {
            pages.put("index", indexPage);
        }
    }

    public void registerPage(HelpChatPage page) {
        if (page == null || page.getId() == null) return;
        pages.put(page.getId(), page);
    }

    public HelpChatPage getPage(String id) {
        if (id == null) return null;
        return pages.get(id);
    }

    @Override
    public String getID() {
        return "chat";
    }

    @Override
    public int getPriority() {
        return Integer.MAX_VALUE;
    }

    @Override
    public void render(CommandActor actor, CommandNode node, int page) {
        if (actor == null) return;

        if (node == null || (page <= 0 && pages.containsKey("index"))) {
            renderIndex(actor);
            return;
        }

        List<CommandNode> entries = node.getPrimaryChildren().isEmpty()
                ? Collections.singletonList(node)
                : node.getPrimaryChildren();

        int maxPage = Math.max(1, (int) Math.ceil(entries.size() / (double) CommandHelp.PAGE_SIZE));
        int safePage = Math.min(Math.max(1, page), maxPage);

        int fromIndex = (safePage - 1) * CommandHelp.PAGE_SIZE;
        int toIndex = Math.min(fromIndex + CommandHelp.PAGE_SIZE, entries.size());
        List<CommandNode> pageEntries = entries.subList(fromIndex, toIndex);

        Plugin owner = resolveOwningPlugin(node);
        String helpPrefix = resolveHelpCommandPrefix(owner, node);
        createCommandHelp(node, pageEntries, safePage, maxPage, helpPrefix).send(owner, actor);
    }

    protected HelpChatPage createCommandHelp(CommandNode node, List<CommandNode> pageEntries,
                                             int page, int maxPage, String helpPrefix) {
        return new CommandHelp(node, pageEntries, page, maxPage, helpPrefix);
    }

    protected void renderIndex(CommandActor actor) {
        Plugin host = CorePlugin.isInitialized() ? CorePlugin.get().getHost() : null;
        HelpChatPage index = pages.get("index");
        if (index != null) {
            index.send(host, actor);
            return;
        }

        Text.format(DIVIDER).send(host, actor);
        if (host != null) {
            PluginMetadata metadata = host.getMetadata();
            String name = metadata != null && metadata.name() != null ? metadata.name() : host.id();
            Text.format("&e" + name + " &7Help").send(host, actor);
            if (metadata != null && metadata.description() != null && !metadata.description().isEmpty()) {
                Text.format("&7" + metadata.description()).send(host, actor);
            }
            if (metadata != null && metadata.mainCommandName() != null && !metadata.mainCommandName().isEmpty()) {
                String cmd = "/" + metadata.mainCommandName() + " help";
                Text.format("<click:run_command:'" + cmd + "'>&7Use &b" + cmd + " &7to view commands.</click>")
                        .send(host, actor);
            }
        } else {
            Text.format("&eCommands Help").send(actor);
            Text.format("&7No commands available.").send(actor);
        }
        Text.format(DIVIDER).send(host, actor);
    }

    protected Plugin resolveOwningPlugin(CommandNode targetNode) {
        if (!CorePlugin.isInitialized() || targetNode == null) return null;

        CommandNode rootAncestor = targetNode;
        while (rootAncestor.getParent() != null) {
            rootAncestor = rootAncestor.getParent();
        }
        return findOwningPlugin(rootAncestor);
    }

    protected String resolveHelpCommandPrefix(Plugin owner, CommandNode targetNode) {
        if (owner == null || owner.getMetadata() == null || targetNode == null) return null;

        String mainCommandName = owner.getMetadata().mainCommandName();
        if (mainCommandName == null || mainCommandName.isEmpty()) return null;

        CommandNode rootAncestor = targetNode;
        while (rootAncestor.getParent() != null) {
            rootAncestor = rootAncestor.getParent();
        }

        CommandManager commandManager = owner.getCommandManager();
        CommandNode mainNode = commandManager != null ? commandManager.getMainCommandNode() : null;

        if (mainNode != null && mainNode.equals(rootAncestor)) {
            if (targetNode.equals(mainNode)) {
                return "/" + mainCommandName + " help";
            }
            String fullPath = targetNode.getCommandPath();
            String prefixToStrip = mainNode.getId() + ".";
            String relative = fullPath.startsWith(prefixToStrip)
                    ? fullPath.substring(prefixToStrip.length())
                    : fullPath;
            return "/" + mainCommandName + " help " + relative.replace(".", " ");
        }

        return "/" + mainCommandName + " help " + targetNode.getCommandPath().replace(".", " ");
    }

    private Plugin findOwningPlugin(CommandNode rootAncestor) {
        for (Plugin plugin : CorePlugin.get().getPlugins().values()) {
            CommandManager manager = plugin.getCommandManager();
            if (manager == null) continue;
            if (rootAncestor.equals(manager.getMainCommandNode())) return plugin;
            if (manager.getRootCommands().containsValue(rootAncestor)) return plugin;
        }
        return CorePlugin.get().getHost();
    }
}
