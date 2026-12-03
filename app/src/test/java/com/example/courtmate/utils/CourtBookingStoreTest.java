package com.example.courtmate.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CourtBookingStoreTest {

    @Test
    public void formatVndUsesVietnameseGroupingAndCurrencyCode() {
        assertEquals("1.250.000 VND", CourtBookingStore.formatVnd(1250000));
    }

    @Test
    public void formatVndFormatsZeroWithoutFractionDigits() {
        assertEquals("0 VND", CourtBookingStore.formatVnd(0));
    }

    @Test
    public void formatVndSupportsLongAmounts() {
        assertEquals("9.000.000.000 VND", CourtBookingStore.formatVnd(9000000000L));
    }
}
