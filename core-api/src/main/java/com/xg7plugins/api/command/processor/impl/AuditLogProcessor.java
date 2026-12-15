package com.xg7plugins.api.command.processor.impl;

import com.xg7plugins.api.command.processor.CommandExecutionContext;
import com.xg7plugins.api.command.processor.CommandProcessor;

public class AuditLogProcessor implements CommandProcessor {

    @Override
    public void preRun(CommandExecutionContext context) {
        context.setAuditForced(true);
    }
}
