package egss.chatapp.notifications;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class EventBus {
    private final Map<Class<?>, List<Consumer<?>>> handlers = new ConcurrentHashMap<>();

    public <E> AutoCloseable subscribe(Class<E> eventType, Consumer<E> handler) {
        var list = handlers.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>());
        list.add(handler);
        return () -> list.remove(handler);
    }

    @SuppressWarnings("unchecked")
    public <E> void publish(E event) {
        if (event == null) return;
        var list = handlers.getOrDefault(event.getClass(), List.of());
        for (var h : list) {
            ((Consumer<E>) h).accept(event);
        }
    }

    public void clearAll() {
        handlers.clear();
    }
}