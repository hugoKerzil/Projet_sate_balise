package eventHandler;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class EventHandler {

    private Map<Class<? extends AbstractEvent>, Set<Object>> registry = new HashMap<>();

    public void clear() {
        registry = new HashMap<>();
    }

    public int registrySize() {
        return registry.size();
    }

    public void send(AbstractEvent event) {
        if (event == null) {
            return;
        }
        Set<Object> listeners = registry.get(event.getClass());
        if (listeners == null || listeners.isEmpty()) {
            return;
        }
        // Copie défensive pour autoriser un désabonnement pendant la notification
        for (Object listener : List.copyOf(listeners)) {
            event.sendTo(listener);
        }
    }

    public void registerListener(Class<? extends AbstractEvent> whichEventType, Object listener) {
        if (whichEventType == null || listener == null) {
            return;
        }
        registry.computeIfAbsent(whichEventType, k -> new HashSet<>()).add(listener);
    }

    public void unregisterListener(Class<? extends AbstractEvent> whichEventType, Object listener) {
        Set<Object> set = registry.get(whichEventType);
        if (set == null) {
            return;
        }
        set.remove(listener);
        if (set.isEmpty()) {
            registry.remove(whichEventType);
        }
    }
}
