/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import best.spectrum.client.SpectrumClient;
import best.spectrum.client.module.Module;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class EventManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(SpectrumClient.MOD_ID);
    private static final EventManager INSTANCE = new EventManager();

    private final Map<Object, List<Handler>> listeners = new IdentityHashMap<>();
    private final Map<Class<?>, List<Handler>> handlersByEvent = new HashMap<>();

    private EventManager() {
    }

    public static EventManager getInstance() {
        return INSTANCE;
    }

    public void register(Object listener) {
        Objects.requireNonNull(listener);
        if (listeners.containsKey(listener)) {
            return;
        }

        List<Handler> handlers = new ArrayList<>();
        for (Method method : listener.getClass().getDeclaredMethods()) {
            if (!method.isAnnotationPresent(Subscribe.class)) {
                continue;
            }
            if (Modifier.isStatic(method.getModifiers()) || method.getReturnType() != void.class
                    || method.getParameterCount() != 1) {
                throw new IllegalArgumentException("Invalid @Subscribe handler: " + method);
            }
            Class<?> eventType = method.getParameterTypes()[0];
            if (eventType.isPrimitive() || Modifier.isAbstract(eventType.getModifiers()) || !method.trySetAccessible()) {
                throw new IllegalArgumentException("Invalid @Subscribe handler: " + method);
            }
            handlers.add(new Handler(listener, method, eventType));
        }

        listeners.put(listener, handlers);
        for (Handler handler : handlers) {
            handlersByEvent.computeIfAbsent(handler.eventType, ignored -> new ArrayList<>()).add(handler);
        }
    }

    public void unregister(Object listener) {
        List<Handler> handlers = listeners.remove(listener);
        if (handlers == null) {
            return;
        }
        for (Handler handler : handlers) {
            handler.registered = false;
            List<Handler> eventHandlers = handlersByEvent.get(handler.eventType);
            eventHandlers.remove(handler);
            if (eventHandlers.isEmpty()) {
                handlersByEvent.remove(handler.eventType);
            }
        }
    }

    public void post(Object event) {
        List<Handler> handlers = handlersByEvent.get(event.getClass());
        if (handlers == null) {
            return;
        }
        for (Handler handler : List.copyOf(handlers)) {
            if (!handler.registered || (handler.listener instanceof Module module && !module.isEligibleForEvents())) {
                continue;
            }
            try {
                handler.method.invoke(handler.listener, event);
            } catch (InvocationTargetException failure) {
                LOGGER.error("Event handler {} threw", handler.method, failure.getCause());
            } catch (IllegalAccessException failure) {
                LOGGER.error("Cannot invoke event handler {}", handler.method, failure);
            }
            if (event instanceof ICancellable cancellable && cancellable.isCancelled()) {
                return;
            }
        }
    }

    private static final class Handler {
        private final Object listener;
        private final Method method;
        private final Class<?> eventType;
        private boolean registered = true;

        private Handler(Object listener, Method method, Class<?> eventType) {
            this.listener = listener;
            this.method = method;
            this.eventType = eventType;
        }
    }
}
