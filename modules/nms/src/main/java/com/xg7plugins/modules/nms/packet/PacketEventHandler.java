package com.xg7plugins.modules.nms.packet;

import com.xg7plugins.api.event.EventPriority;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a {@link PacketListener} method as a packet event handler.
 * First parameter must be {@link PacketEvent} or a packet-wrapper type
 * (e.g. PacketEvents {@code WrapperPlayServerChat}) resolvable from the
 * event's raw packet.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface PacketEventHandler {

    EventPriority priority() default EventPriority.NORMAL;

    boolean ignoreCancelled() default false;

}
