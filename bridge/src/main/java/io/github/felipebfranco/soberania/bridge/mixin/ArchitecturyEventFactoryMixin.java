package io.github.felipebfranco.soberania.bridge.mixin;

import dev.architectury.event.EventFactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

/**
 * Architectury delivers every event to every listener through
 * {@code MethodHandles.lookup().unreflect(method).bindTo(listener).invokeWithArguments(args)}, building a new method handle per call.
 * ManasCore fires two of those events for each living entity on each tick, and the Tensura addons listen to them: on a server with one
 * idle player that dispatch alone took about a quarter of the server thread. Here the handle is built once per listener method and reused.
 */
@Mixin(value = EventFactory.class, remap = false)
public abstract class ArchitecturyEventFactoryMixin {
    @Unique
    private static final ConcurrentHashMap<Method, MethodHandle> soberania$handles = new ConcurrentHashMap<>();
    @Unique
    private static final MethodType soberania$GENERIC = MethodType.methodType(Object.class, Object.class, Object[].class);

    /**
     * @author Soberania
     * @reason reuse one method handle per listener method instead of creating one on every call; same result and same exceptions
     */
    @Overwrite
    @SuppressWarnings("unchecked")
    private static <T, R> R invokeMethod(T listener, Method method, Object[] args) throws Throwable {
        MethodHandle handle = soberania$handles.get(method);
        if (handle == null) {
            handle = MethodHandles.lookup().unreflect(method)
                .asSpreader(Object[].class, method.getParameterCount())
                .asType(soberania$GENERIC);
            soberania$handles.put(method, handle);
        }
        return (R) handle.invokeExact((Object) listener, args);
    }
}
