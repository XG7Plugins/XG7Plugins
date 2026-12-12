package com.xg7plugins.api.command.annotation.conditions;

public @interface ConfigCondition {

    boolean runOnlyOnEnabledWorlds() default false;
    boolean runOnlyOnEnabledRegions() default false;

    String configName() default "";
    String enabledPath() default "";


}
