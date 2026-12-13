package com.xg7plugins.api.utils.reflection;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.SneakyThrows;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.List;

/**
 * Utility class for handling method reflection operations.
 * Provides a simplified interface for invoking methods and handling method annotations.
 */
public class ReflectionMethod {

    private final Object object;
    @Getter
    private final Method method;


    public ReflectionMethod(Object object, Method method) {
        method.setAccessible(true);
        this.method = method;
        this.object = object;
    }

    public ReflectionMethod(Method method) {
        this(null, method);
    }

    public ReflectionObject getRObject() {
        if (object == null) return null;
        return object instanceof ReflectionObject ? (ReflectionObject) object : ReflectionObject.of(object);
    }

    public Object getObject() {
        if (object == null) return null;
        return object instanceof ReflectionObject ? ((ReflectionObject) object).getObject() : object;
    }


    /**
     * Invokes the reflected method with the given arguments.
     *
     * @param args Arguments to pass to the method
     * @param <T>  Return type of the method
     * @return The result of the method invocation cast to type T
     */
    public <T> T invoke(Object... args) {
        try {
            return (T) this.method.invoke(getObject(), args);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }
    @SneakyThrows
    /*
      Invokes the method and wraps the result in a ReflectionObject.
      @param args Arguments to pass to the method
     * @return ReflectionObject wrapping the method's return value
     */
    public ReflectionObject invokeToRObject(Object... args) {
        return new ReflectionObject(this.method.invoke(getObject(), args));
    }

    @SneakyThrows
    /**
     * Creates a new ReflectionMethod instance for the specified method.
     * @param object The object instance containing the method
     * @param name Name of the method to reflect
     * @param parameterTypes Parameter types of the method
     * @return New ReflectionMethod instance
     */
    public static ReflectionMethod of(Object object, String name, Class<?>... parameterTypes) {
        return new ReflectionMethod(object, object.getClass().getDeclaredMethod(name, parameterTypes));
    }

    /**
     * Checks if the method has the specified annotation.
     *
     * @param annotationClass The annotation class to check for
     * @return true if the method has the annotation, false otherwise
     */
    public boolean hasAnnotation(Class<? extends Annotation> annotationClass) {
        return method.isAnnotationPresent(annotationClass);
    }

    /**
     * Gets the specified annotation from the method if present.
     *
     * @param annotationClass The annotation class to retrieve
     * @param <T>             The type of the annotation
     * @return The annotation instance if present, null otherwise
     */
    public <T extends Annotation> T getAnnotation(Class<T> annotationClass) {
        return method.getAnnotation(annotationClass);
    }

    public Annotation[] getAnnotations() {
        return method.getAnnotations();
    }

    public List<Class<?>> getParamsTypes() {
        return Arrays.asList(method.getParameterTypes());
    }

    public Parameter[] getParameters() {
        return method.getParameters();
    }

    public int getParameterCount() {
        return method.getParameterCount();
    }

}