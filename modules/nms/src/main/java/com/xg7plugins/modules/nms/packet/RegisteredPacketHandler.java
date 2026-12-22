package com.xg7plugins.modules.nms.packet;

import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import lombok.Getter;

import java.lang.annotation.Annotation;

/**
 * Binds a plugin, listener, reflected method and {@link PacketEventHandler}
 * for a packet handler — the packet-bus counterpart of core-api's
 * {@code RegisteredHandler}.
 */
@Getter
public class RegisteredPacketHandler {

    private final Plugin plugin;
    private final Listener listener;
    private final ReflectionMethod method;
    private final Class<?> eventType;
    private final PacketEventHandler handlerAnnotation;

    public RegisteredPacketHandler(Plugin plugin, Listener listener, ReflectionMethod method, Class<?> eventType) {
        if (!method.hasAnnotation(PacketEventHandler.class)) {
            throw new IllegalArgumentException("Method " + method.getMethod().getName() + " is not annotated with @PacketEventHandler");
        }

        this.plugin = plugin;
        this.listener = listener;
        this.method = method;
        this.eventType = eventType;
        this.handlerAnnotation = method.getAnnotation(PacketEventHandler.class);
    }

    public <A extends Annotation> A getAnnotation(Class<A> annotationClass) {
        return method.getAnnotation(annotationClass);
    }

    public boolean hasAnnotation(Class<? extends Annotation> annotationClass) {
        return method.hasAnnotation(annotationClass);
    }

    public void invoke(Object event) {
        method.invoke(event);
    }
}
