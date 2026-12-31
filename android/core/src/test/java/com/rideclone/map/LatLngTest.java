package com.rideclone.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LatLngTest {

    @Test
    void keepsItsCoordinates() {
        LatLng manila = new LatLng(14.5700, 120.9900);

        assertEquals(14.5700, manila.lat());
        assertEquals(120.9900, manila.lng());
    }

    @ParameterizedTest
    @CsvSource({"90.1,0", "-90.1,0", "0,180.1", "0,-180.1", "NaN,0", "0,NaN"})
    void rejectsImpossibleCoordinates(double lat, double lng) {
        assertThrows(IllegalArgumentException.class, () -> new LatLng(lat, lng));
    }
}
