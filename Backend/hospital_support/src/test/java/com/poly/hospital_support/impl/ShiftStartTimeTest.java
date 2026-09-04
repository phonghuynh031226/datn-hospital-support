package com.poly.hospital_support.impl;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class ShiftStartTimeTest {
    private final CaLamViecServiceImpl service = new CaLamViecServiceImpl(null, null, null);
    private final LocalDate date = LocalDate.of(2026, 9, 4);

    @Test void rejectsEarlyAfternoonAndFutureDate() {
        assertThrows(IllegalArgumentException.class, () -> service.validateShiftStart(date, "CHIEU", date.atTime(12, 30)));
        assertThrows(IllegalArgumentException.class, () -> service.validateShiftStart(date.plusDays(1), "SANG", date.atTime(8, 0)));
    }
    @Test void acceptsExactStartAndRejectsExactEnd() {
        assertDoesNotThrow(() -> service.validateShiftStart(date, "CHIEU", date.atTime(13, 0)));
        assertDoesNotThrow(() -> service.validateShiftStart(date, "SANG", date.atTime(7, 0)));
        assertThrows(IllegalArgumentException.class, () -> service.validateShiftStart(date, "SANG", date.atTime(11, 30)));
        assertThrows(IllegalArgumentException.class, () -> service.validateShiftStart(date, "CA_NGAY", date.atTime(17, 0)));
    }
}
