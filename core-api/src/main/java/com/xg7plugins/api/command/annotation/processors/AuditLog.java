package com.xg7plugins.api.command.annotation.processors;

import com.xg7plugins.api.command.processor.impl.AuditLogProcessor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@CommandProcessorLink(AuditLogProcessor.class)
public @interface AuditLog {
}
