package com.fadedmods.fadeddepths.world;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;

/**
 * Build-neutral access to {@code IsoGridSquare.getObjects()}.
 *
 * <p>42.20/42.21 return {@code zombie.util.list.PZArrayList<IsoObject>}; 42.22 returns
 * {@code java.util.List<IsoObject>}. A direct call bakes the compile-time return type into the
 * call-site descriptor and throws {@link NoSuchMethodError} on the other builds, so the method is
 * resolved once at runtime and adapted to {@link List} (both return types implement it).
 */
public final class SquareObjects {
    private static final MethodHandle GET_OBJECTS = resolve();

    private SquareObjects() {
    }

    private static MethodHandle resolve() {
        try {
            var method = IsoGridSquare.class.getMethod("getObjects");
            if (!List.class.isAssignableFrom(method.getReturnType())) {
                throw new IllegalStateException("IsoGridSquare.getObjects() returns " + method.getReturnType().getName());
            }
            return MethodHandles.publicLookup().unreflect(method)
                    .asType(MethodType.methodType(List.class, IsoGridSquare.class));
        } catch (ReflectiveOperationException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    @SuppressWarnings("unchecked")
    public static List<IsoObject> of(IsoGridSquare square) {
        if (square == null) {
            return null;
        }
        try {
            return (List<IsoObject>) GET_OBJECTS.invokeExact(square);
        } catch (RuntimeException | Error exception) {
            throw exception;
        } catch (Throwable throwable) {
            throw new IllegalStateException(throwable);
        }
    }
}