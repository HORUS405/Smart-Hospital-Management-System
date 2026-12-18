package com.hospital.core;

import com.hospital.util.HospitalEvent;

/**
 * Observer Pattern (Behavioral): Listener interface notified when hospital domain events occur
 * (e.g., appointment state changes, queue updates, prescriptions, payments).
 */
@FunctionalInterface
public interface HospitalEventListener {
    void onEvent(HospitalEvent event);
}
