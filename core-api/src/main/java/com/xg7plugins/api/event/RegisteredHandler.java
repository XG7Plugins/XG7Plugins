package com.xg7plugins.api.event;

import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import lombok.Getter;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;

@Getter
public class RegisteredHandler {

    private final Plugin plugin;
    private final Listener listener;
    private final ReflectionMethod method;
    private final Class<?> eventType;
    private final EventHandler handlerAnnotation;

    public RegisteredHandler(Plugin plugin, Listener listener, ReflectionMethod method, Class<?> eventType) {

        if (!method.hasAnnotation(EventHandler.class)) {
            throw new IllegalArgumentException("Method " + method.getMethod().getName() + " is not annotated with @EventHandler");
        }

        this.plugin = plugin;
        this.listener = listener;
        this.method = method;
        this.handlerAnnotation = method.getAnnotation(EventHandler.class);
        this.eventType = eventType;
    }

    public <A extends Annotation> A getAnnotation(Class<A> annotationClass) {
        return method.getAnnotation(annotationClass);
    }

    public boolean hasAnnotation(Class<? extends Annotation> annotationClass) {
        return method.hasAnnotation(annotationClass);
    }

    public void invoke(Object event) {
        method.invoke(listener, event);
    }


}
