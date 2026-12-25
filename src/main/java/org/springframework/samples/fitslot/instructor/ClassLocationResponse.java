package org.springframework.samples.fitslot.instructor;

import org.springframework.samples.fitslot.classes.Room;

public record ClassLocationResponse(
        String gymName,
        String address,
        Room room) {
}
