package com.xg7plugins.api.command.node;

import com.xg7plugins.api.command.CommandCondition;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import lombok.Getter;
import lombok.Setter;

import java.util.*;

@Getter
public class CommandNode {

    private final String id;

    @Setter
    private String description;
    @Setter
    private String permission;

    private CommandNode parent;

    private final Map<String, CommandNode> children = new LinkedHashMap<>();

    private final List<CommandNode> primaryChildren = new ArrayList<>();

    @Setter
    private ReflectionMethod method;
    @Setter
    private List<CommandArg> defaultArgs = new ArrayList<>();
    private final String rawSyntax;

    private final List<CommandCondition> conditions = new ArrayList<>();

    public CommandNode(String id, String description, String permission, String rawSyntax) {
        this.id = id.toLowerCase();
        this.description = description;
        this.permission = permission;
        this.rawSyntax = rawSyntax;
    }

    public void addChild(CommandNode child) {
        child.parent = this;
        this.children.put(child.getId(), child);
        if (!this.primaryChildren.contains(child)) {
            this.primaryChildren.add(child);
        }
    }

    public void registerChildAlias(String alias, CommandNode child) {
        this.children.put(alias.toLowerCase(), child);
    }

    public Optional<CommandNode> getChild(String name) {
        return Optional.ofNullable(children.get(name.toLowerCase()));
    }

    public void addCondition(CommandCondition condition) {
        this.conditions.add(condition);
    }

    public boolean hasExecutor() {
        return this.method != null;
    }

    public String getFullPath() {
        if (parent == null) return id;
        return parent.getFullPath() + "." + id;
    }

    @Override
    public String toString() {
        return "CommandNode{" +
                "id='" + id + '\'' +
                ", path='" + getFullPath() + '\'' +
                ", parent=" + (parent == null ? "none" : parent.getId()) +
                ", children=" + children.keySet() +
                ", method=" + (method == null ? "none" : method.getMethod().getDeclaringClass().getSimpleName() + "#" + method.getMethod().getName() + "()") +
                '}';
    }
}