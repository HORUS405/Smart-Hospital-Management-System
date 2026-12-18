package com.hospital.appointment;

import com.hospital.exception.InvalidStateTransitionException;

/**
 * State Pattern (Behavioral) + Open/Closed Principle (OCP):
 * Encapsulates allowed and disallowed lifecycle transitions for each {@link AppointmentStatus}.
 */
public interface AppointmentState {
    AppointmentStatus getStatus();

    default void checkIn(Appointment appointment) {
        throw illegal("check in");
    }

    default void startConsultation(Appointment appointment) {
        throw illegal("start consultation");
    }

    default void complete(Appointment appointment) {
        throw illegal("complete");
    }

    default void cancel(Appointment appointment) {
        throw illegal("cancel");
    }

    default void markNoShow(Appointment appointment) {
        throw illegal("mark as no-show");
    }

    default boolean canReschedule() {
        return false;
    }

    default InvalidStateTransitionException illegal(String action) {
        return new InvalidStateTransitionException(
                "Cannot " + action + " an appointment that is currently " + getStatus().getDisplayName() + ".");
    }

    static AppointmentState fromStatus(AppointmentStatus status) {
        if (status == null) {
            return new BookedState();
        }
        return switch (status) {
            case BOOKED -> new BookedState();
            case CHECKED_IN -> new CheckedInState();
            case IN_PROGRESS -> new InProgressState();
            case COMPLETED -> new CompletedState();
            case CANCELLED -> new CancelledState();
            case NO_SHOW -> new NoShowState();
        };
    }

    class BookedState implements AppointmentState {
        @Override
        public AppointmentStatus getStatus() {
            return AppointmentStatus.BOOKED;
        }

        @Override
        public void checkIn(Appointment appointment) {
            appointment.setStatus(AppointmentStatus.CHECKED_IN);
        }

        @Override
        public void cancel(Appointment appointment) {
            appointment.setStatus(AppointmentStatus.CANCELLED);
        }

        @Override
        public void markNoShow(Appointment appointment) {
            appointment.setStatus(AppointmentStatus.NO_SHOW);
        }

        @Override
        public boolean canReschedule() {
            return true;
        }
    }

    class CheckedInState implements AppointmentState {
        @Override
        public AppointmentStatus getStatus() {
            return AppointmentStatus.CHECKED_IN;
        }

        @Override
        public void startConsultation(Appointment appointment) {
            appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        }

        @Override
        public void cancel(Appointment appointment) {
            appointment.setStatus(AppointmentStatus.CANCELLED);
        }

        @Override
        public void markNoShow(Appointment appointment) {
            appointment.setStatus(AppointmentStatus.NO_SHOW);
        }
    }

    class InProgressState implements AppointmentState {
        @Override
        public AppointmentStatus getStatus() {
            return AppointmentStatus.IN_PROGRESS;
        }

        @Override
        public void complete(Appointment appointment) {
            appointment.setStatus(AppointmentStatus.COMPLETED);
        }
    }

    class CompletedState implements AppointmentState {
        @Override
        public AppointmentStatus getStatus() {
            return AppointmentStatus.COMPLETED;
        }
    }

    class CancelledState implements AppointmentState {
        @Override
        public AppointmentStatus getStatus() {
            return AppointmentStatus.CANCELLED;
        }
    }

    class NoShowState implements AppointmentState {
        @Override
        public AppointmentStatus getStatus() {
            return AppointmentStatus.NO_SHOW;
        }
    }
}
