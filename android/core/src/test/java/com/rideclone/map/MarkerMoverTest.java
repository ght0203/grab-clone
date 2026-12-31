package com.rideclone.map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MarkerMoverTest {

    private static final LatLng START = new LatLng(14.5700, 120.9900);
    private static final LatLng END = new LatLng(14.5800, 121.0100);

    // A hand-written fake: it records calls instead of drawing a map.
    private static final class FakeMap implements MapAdapter {
        final List<LatLng> centers = new ArrayList<>();
        final List<LatLng> markers = new ArrayList<>();

        @Override
        public void centerOn(LatLng position) {
            centers.add(position);
        }

        @Override
        public void showDriver(LatLng position) {
            markers.add(position);
        }

        LatLng lastMarker() {
            return markers.get(markers.size() - 1);
        }
    }

    private final FakeMap map = new FakeMap();
    // Each move takes 1000 ms. Time is passed in, so tests never sleep.
    private final MarkerMover mover = new MarkerMover(map, 1000);

    private static void assertNear(LatLng expected, LatLng actual) {
        assertEquals(expected.lat(), actual.lat(), 1e-9);
        assertEquals(expected.lng(), actual.lng(), 1e-9);
    }

    @Test
    void firstFixPlacesMarkerAndCentersMap() {
        mover.moveTo(START, 0);

        assertEquals(List.of(START), map.markers);
        assertEquals(List.of(START), map.centers);
    }

    @Test
    void laterFixesDoNotRecenterTheMap() {
        mover.moveTo(START, 0);
        mover.moveTo(END, 5000);

        assertEquals(1, map.centers.size());
    }

    @Test
    void halfwayThroughTheMarkerIsAtTheMidpoint() {
        mover.moveTo(START, 0);
        mover.moveTo(END, 5000);

        mover.onFrame(5500);

        assertNear(new LatLng(14.5750, 121.0000), map.lastMarker());
    }

    @Test
    void markerStopsAtTheTarget() {
        mover.moveTo(START, 0);
        mover.moveTo(END, 5000);

        mover.onFrame(9000);

        assertNear(END, map.lastMarker());
    }

    @Test
    void newTargetStartsFromWhereTheMarkerIsNow() {
        mover.moveTo(START, 0);
        mover.moveTo(END, 5000);

        mover.moveTo(START, 5500); // turn back halfway
        mover.onFrame(6000);

        assertNear(new LatLng(14.5725, 120.9950), map.lastMarker());
    }

    @Test
    void nothingIsRedrawnAfterArrival() {
        mover.moveTo(START, 0);
        mover.moveTo(END, 5000);
        mover.onFrame(6000);
        int drawn = map.markers.size();

        mover.onFrame(6016);

        assertEquals(drawn, map.markers.size());
    }
}
