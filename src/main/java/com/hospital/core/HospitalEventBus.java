package com.hospital.core;

import com.hospital.util.HospitalEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Observer Pattern (Behavioral): Concrete Subject that broadcasts hospital events to registered
 * observers (Live Queue GUI, Dashboard GUI, Activity Feed) and retains recent activity history.
 */
public class HospitalEventBus {
    private static final int MAX_HISTORY = 200;

    private final List<HospitalEventListener> listeners = new CopyOnWriteArrayList<>();
    private final Deque<HospitalEvent> recentEvents = new ConcurrentLinkedDeque<>();

    public void subscribe(HospitalEventListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void unsubscribe(HospitalEventListener listener) {
        listeners.remove(listener);
    }

    public void publish(HospitalEvent event) {
        if (event == null) {
            return;
        }
        recentEvents.addFirst(event);
        while (recentEvents.size() > MAX_HISTORY) {
            recentEvents.removeLast();
        }
        for (HospitalEventListener listener : listeners) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException ignored) {
                // Keep observer dispatch resilient if one UI listener fails
            }
        }
    }

    public List<HospitalEvent> getRecentEvents() {
        return Collections.unmodifiableList(new ArrayList<>(recentEvents));
    }

    public void clearHistory() {
        recentEvents.clear();
    }
}
