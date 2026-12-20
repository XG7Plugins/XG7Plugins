package com.xg7plugins.api.command.node;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.command.condition.CommandExecutionCondition;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import lombok.Data;

import java.util.*;
import java.util.stream.Collectors;

@Data
public class CommandNode {

    private final String id;
    private final Plugin plugin;
    private String description;
    private String permission;
    private Set<String> aliases = new HashSet<>();

    private CommandNode parent;
    private final ReflectionClass holderClass;

    private final Map<String, CommandNode> children = new LinkedHashMap<>();
    private final List<CommandNode> primaryChildren = new ArrayList<>();
    private final List<CommandMethod> commandMethods = new ArrayList<>();

    private final List<CommandNodeProcessor> nodeProcessors = new ArrayList<>();
    private final List<CommandExecutionCondition> executionConditions = new ArrayList<>();

    private final Map<String, Object> metadataMap = new HashMap<>();

    public CommandNode(String id, Plugin plugin, String description, String permission, ReflectionClass holderClass) {
        this.id = StringCases.toLowerCase(id);
        this.plugin = plugin;
        this.description = description;
        this.permission = permission;
        this.holderClass = holderClass;
    }

    public void addChild(CommandNode child) {
        child.parent = this;
        this.children.put(child.getId(), child);
        if (!this.primaryChildren.contains(child)) {
            this.primaryChildren.add(child);
        }
        for (String alias : child.getAliases()) {
            this.children.put(StringCases.toLowerCase(alias), child);
        }
    }

    public void attachRoot(CommandNode rootCmd) {
        this.children.put(rootCmd.getId(), rootCmd);
        if (!this.primaryChildren.contains(rootCmd)) {
            this.primaryChildren.add(rootCmd);
        }
        for (String alias : rootCmd.getAliases()) {
            this.children.put(StringCases.toLowerCase(alias), rootCmd);
        }
    }

    public void addMethod(CommandMethod commandMethod) {
        this.commandMethods.add(commandMethod);
        this.commandMethods.sort(Comparator.comparingInt(CommandMethod::getSpecificityScore).reversed());
    }

    public void addAlias(String alias) {
        this.aliases.add(alias);
    }
    public void addAliases(Collection<String> aliases) {
        this.aliases.addAll(aliases);
    }
    public void addAliases(String... aliases) {
        addAliases(Arrays.asList(aliases));
    }

    public void registerChildAlias(String alias, CommandNode child) {
        this.children.put(StringCases.toLowerCase(alias), child);
    }

    public Optional<CommandNode> getChild(String name) {
        return Optional.ofNullable(children.get(StringCases.toLowerCase(name)));
    }

    public void addNodeProcessor(CommandNodeProcessor processor) {
        this.nodeProcessors.add(processor);
    }

    public void addExecutionCondition(CommandExecutionCondition condition) {
        this.executionConditions.add(condition);
    }

    public boolean isRoot() {
        return this.parent == null;
    }

    public boolean hasExecutor() {
        return !this.commandMethods.isEmpty();
    }

    public String getCommandPath() {
        if (parent == null) return id;
        return parent.getCommandPath() + "." + id;
    }
    public String getFullSyntax() {
        String base = "/" + getCommandPath().replace(".", " ");

        if (!hasExecutor()) {
            if (primaryChildren.isEmpty()) return base;
            String subs = primaryChildren.stream()
                    .map(CommandNode::getId)
                    .collect(Collectors.joining("|", "<", ">"));
            return base + " " + subs;
        }

        if (commandMethods.size() == 1) {
            String syntax = commandMethods.get(0).getRawSyntax();
            return syntax.isEmpty() ? base : base + " " + syntax;
        }

        return commandMethods.stream()
                .map(m -> m.getRawSyntax().isEmpty() ? base : base + " " + m.getRawSyntax())
                .collect(Collectors.joining(" | "));
    }

    @Override
    public String toString() {
        return "CommandNode{" +
                "id='" + id + '\'' +
                ", path='" + getCommandPath() + '\'' +
                ", parent=" + (parent == null ? "none" : parent.getId()) +
                ", children=" + children.keySet() +
                ", methods=" + commandMethods +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CommandNode)) return false;
        CommandNode that = (CommandNode) o;
        return Objects.equals(getCommandPath(), that.getCommandPath())
                && Objects.equals(description, that.description)
                && Objects.equals(permission, that.permission);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getCommandPath(), description, permission);
    }

    public void setMetadata(String key, Object value) {
        metadataMap.put(key, value);
    }

    public <T> Optional<T> getMetadata(String key) {
        return Optional.of( (T) metadataMap.get(key));
    }
}