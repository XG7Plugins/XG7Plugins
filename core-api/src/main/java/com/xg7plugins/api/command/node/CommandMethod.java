package com.xg7plugins.api.command.node;

import com.xg7plugins.api.command.argument.CommandArg;
import com.xg7plugins.api.command.condition.CommandExecutionCondition;
import com.xg7plugins.api.command.processor.CommandProcessor;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.*;

@Data
@AllArgsConstructor
public class CommandMethod {

    private final ReflectionClass holderClass;
    private ReflectionMethod method;

    private final List<CommandExecutionCondition> executionConditions = new ArrayList<>();
    private final List<CommandArg> args = new ArrayList<>();
    private final List<CommandProcessor> processors = new ArrayList<>();
    private final Map<String, Object> metadataMap = new HashMap<>();

    private String rawSyntax;

    public void addExecutionCondition(CommandExecutionCondition condition) {
        this.executionConditions.add(condition);
    }

    public long getRequiredArgsCount() {
        return args.stream().filter(CommandArg::isRequired).count();
    }

    //For executing organization
    public int getSpecificityScore() {
        int score = 0;
        for (CommandArg arg : args) {
            if (arg.isGreedy()) {
                score += 1;
            } else if (arg.isRequired()) {
                score += 100;
            } else {
                score += 10;
            }
        }
        return score;
    }

    public void setMetadata(String key, Object value) {
        metadataMap.put(key, value);
    }

    public <T> Optional<T> getMetadata(String key) {
        return Optional.of( (T) metadataMap.get(key));
    }

}
