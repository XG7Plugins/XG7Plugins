package com.xg7plugins.api.command.node;

import com.xg7plugins.api.command.condition.CommandCondition;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import lombok.Getter;
import lombok.Setter;

import java.util.*;

@Getter
@Setter
public class  CommandNode {

    private final String id;
    private String description;
    private String permission;
    private List<String> aliases = new ArrayList<>();

    private CommandNode parent;
    private final ReflectionClass holderClass;

    private final Map<String, CommandNode> children = new LinkedHashMap<>();
    private final List<CommandNode> primaryChildren = new ArrayList<>();

    private ReflectionMethod method;
    private List<CommandArg> args = new ArrayList<>();
    private String rawSyntax;

    private final List<CommandCondition> conditions = new ArrayList<>();

    public CommandNode(ReflectionClass holderClass, String id, String description, String permission, String rawSyntax) {
        this.id = id.toLowerCase();
        this.holderClass = holderClass;
        this.description = description;
        this.permission = permission;
        this.rawSyntax = rawSyntax;
    }

    public CommandNode(String id, String description, String permission, String rawSyntax) {
        this(null, id, description, permission, rawSyntax);
    }

    public void addChild(CommandNode child) {
        child.parent = this;
        this.children.put(child.getId(), child);
        if (!this.primaryChildren.contains(child)) {
            this.primaryChildren.add(child);
        }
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

    public boolean isRoot() {
        return this.parent == null;
    }

    public String getFullPath() {
        if (parent == null) return id;
        return parent.getFullPath() + "." + id;
    }

    public String getFullSyntax() {
        return "/" + id + " " + rawSyntax;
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