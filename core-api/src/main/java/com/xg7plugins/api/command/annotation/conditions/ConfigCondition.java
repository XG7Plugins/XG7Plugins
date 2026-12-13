package com.xg7plugins.api.command.annotation.conditions;

// @CommandConditionLink
public @interface ConfigCondition {

    boolean runOnlyOnEnabledWorlds() default false;
    boolean runOnlyOnEnabledRegions() default false;

    String configName() default "";
    String enabledPath() default "";


}
