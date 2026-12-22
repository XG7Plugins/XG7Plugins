package com.xg7plugins.api.utils.reflection;

import lombok.Getter;
import lombok.SneakyThrows;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A utility class that provides reflection-based access to object fields and methods.
 * This class simplifies the process of accessing and modifying private fields
 * and invoking methods through reflection.
 */
@Getter
public class ReflectionObject {

    private final Object object;
    private final Class<?> objectClass;
    private final ReflectionClass rClass;

    /**
     * Creates a new ReflectionObject instance.
     *
     * @param object The target object to reflect upon (must not be null)
     * @throws IllegalArgumentException if the object parameter is null
     */
    public ReflectionObject(Object object) {
        if (object == null) {
            throw new IllegalArgumentException("Object cannot be null");
        }
        this.object = object;
        this.objectClass = object.getClass();
        this.rClass = new ReflectionClass(objectClass);
    }

    public ReflectionObject(Object object, Class<?> objectClass) {
        this.object = object;
        this.objectClass = objectClass;
        this.rClass = new ReflectionClass(objectClass);
    }

    /**
     * Static factory method to create a ReflectionObject instance.
     *
     * @param object The target object to reflect upon
     * @return A new ReflectionObject instance
     */
    public static ReflectionObject of(Object object) {
        return new ReflectionObject(object);
    }

    public static ReflectionObject of(Object object, Class<?> objectClass) {
        return new ReflectionObject(object, objectClass);
    }

    /**
     * Sets the value of a field in the reflected object.
     *
     * @param name  The name of the field to set
     * @param value The value to set the field to
     */
    public void setField(String name, Object value) {
        try {
            Field field = objectClass.getDeclaredField(name);
            field.setAccessible(true);
            field.set(object, value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Static utility method to set a field value in any object.
     *
     * @param object The target object
     * @param name   The name of the field to set
     * @param value  The value to set the field to
     */
    public static void setField(Object object, String name, Object value) {
        try {
            Field field = object.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(object, value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Gets the value of a field from the reflected object.
     *
     * @param name The name of the field to get
     * @param <T>  The type to cast the field value to
     * @return The value of the field, or null if an error occurs
     */
    public <T> T getField(String name) {
        try {
            Field field = objectClass.getDeclaredField(name);
            field.setAccessible(true);
            return (T) field.get(object);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        } catch (NoSuchFieldException ignored) {}
        return null;
    }

    public ReflectionObject getFieldRObject(String name) {
        return ReflectionObject.of(getField(name));
    }

    public List<Field> getFields() {
        List<Field> fields = new ArrayList<>();
        Class<?> current = objectClass;

        while (current != null && current != Object.class) {
            fields.addAll(Arrays.asList(current.getDeclaredFields()));
            current = current.getSuperclass();
        }

        return fields;
    }

    /**
     * Gets the value of a field from a specific superclass of the reflected object.
     *
     * @param clazz The superclass containing the field
     * @param name  The name of the field to get
     * @param <T>   The type to cast the field value to
     * @return The value of the field, or null if an error occurs
     */
    public <T> T getFieldFromSuperClass(Class<?> clazz, String name) throws NoSuchFieldException, IllegalAccessException {
        Field field = clazz.getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(object);
    }

    /**
     * Gets a reflected method from the object's class.
     *
     * @param name           The name of the method to get
     * @param parameterTypes The parameter types of the method
     * @return A ReflectionMethod instance for the specified method
     */
    @SneakyThrows
    public ReflectionMethod getMethod(String name, Class<?>... parameterTypes) {
        return new ReflectionMethod(this, objectClass.getMethod(name, parameterTypes));
    }

    public List<ReflectionMethod> getMethods() {
        List<ReflectionMethod> methods = new ArrayList<>();
        Class<?> current = objectClass;

        while (current != null && current != Object.class && current != Class.class) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.isBridge() || method.isSynthetic()) continue;
                methods.add(new ReflectionMethod(this.object, method));
            }
            current = current.getSuperclass();
        }

        return methods;
    }

}
