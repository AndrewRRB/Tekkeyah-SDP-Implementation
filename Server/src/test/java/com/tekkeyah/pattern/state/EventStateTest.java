package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.EventStatus;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.entity.Workshop;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.tekkeyah.model.entity.EventStatus.*;
import static org.junit.jupiter.api.Assertions.*;

/** The transition note of the class diagram, as tests. No Spring and no database. */
class EventStateTest {

    private final User user = new User("Mona", "mona@example.com", "010", null);

    private Event eventIn(EventStatus status) {
        Event event = new Workshop();
        event.setTitle("Test");
        event.setCapacity(2);
        event.register(user); // while it is still SCHEDULED
        if (status == ONGOING || status == COMPLETED) event.start();
        if (status == COMPLETED) event.complete();
        if (status == CANCELLED) event.cancel("rain");
        assertEquals(status, event.getStatus());
        return event;
    }

    private void check(boolean allowed, Runnable action) {
        if (allowed) assertDoesNotThrow(action::run);
        else assertThrows(IllegalStateException.class, action::run);
    }

    @ParameterizedTest
    @CsvSource({
            // state,    register, attend, start, complete, cancel, remind
            "SCHEDULED,  true,     false,  true,  false,    true,   true",
            "ONGOING,   false,    true,   false, true,     true,   false",
            "COMPLETED,  false,    false,  false, false,    false,  false",
            "CANCELLED,  false,    false,  false, false,    false,  false"})
    void allowedActions(EventStatus in, boolean register, boolean attend, boolean start,
                        boolean complete, boolean cancel, boolean remind) {
        User other = new User("Omar", "omar@example.com", "010", null);
        check(register, () -> eventIn(in).register(other));
        check(attend, () -> eventIn(in).recordAttendance(user));
        check(start, () -> eventIn(in).start());
        check(complete, () -> eventIn(in).complete());
        check(cancel, () -> eventIn(in).cancel("rain"));
        check(remind, () -> eventIn(in).sendReminders());
    }

    @Test
    void refusedActionChangesNothing() {
        Event event = eventIn(COMPLETED);
        var error = assertThrows(IllegalStateException.class, () -> event.cancel("rain"));
        assertEquals("Cannot cancel the event: event is COMPLETED", error.getMessage());
        assertEquals(COMPLETED, event.getStatus());
    }

    @Test
    void registerStopsWhenFull() {
        Event event = eventIn(SCHEDULED);
        event.register(new User("Omar", "omar@example.com", "010", null));
        assertThrows(IllegalStateException.class,
                () -> event.register(new User("Sara", "sara@example.com", "010", null)));
    }

    @Test
    void registrationCanOnlyBeCancelledBeforeTheStart() {
        Event scheduled = eventIn(SCHEDULED);
        scheduled.getRegistrations().get(0).cancel();
        assertEquals(2, scheduled.getAvailableSeats());
        assertThrows(IllegalStateException.class, () -> eventIn(ONGOING).getRegistrations().get(0).cancel());
    }
}
