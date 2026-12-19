package com.xg7plugins.modules.database.processor;

import com.xg7plugins.modules.database.entity.Entity;

public class IllegalEntityException extends IllegalArgumentException {
    public IllegalEntityException(Class<? extends Entity> entity) {
        super(entity.getName() + " entity must have an empty constructor!");
    }
}
