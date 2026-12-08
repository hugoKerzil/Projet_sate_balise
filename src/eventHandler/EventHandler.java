package eventHandler;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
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
        if (listeners == null) {
            return;
        }
        Iterator<Object> itor = listeners.iterator();
        while (itor.hasNext()) {
            event.sendTo(itor.next());
        }
    }

    public void registerListener(Class<? extends AbstractEvent> whichEventType, Object listener) {
        Set<Object> set = registry.get(whichEventType);
        if (set == null) {
            set = new HashSet<>();
            registry.put(whichEventType, set);
        }
        set.add(listener);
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