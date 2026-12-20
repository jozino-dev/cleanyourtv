package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class SlideshowOrderTest {

    @Test
    public void everyPictureShowsOnceBeforeAnyRepeats() {
        List<Integer> items = Arrays.asList(1, 2, 3, 4, 5, 6, 7);
        for (int seed = 0; seed < 50; seed++) {
            SlideshowOrder<Integer> order = new SlideshowOrder<>(items, new Random(seed));
            for (int round = 0; round < 4; round++) {
                Set<Integer> seen = new HashSet<>();
                for (int i = 0; i < items.size(); i++) seen.add(order.next());
                assertEquals(new HashSet<>(items), seen);
            }
        }
    }

    @Test
    public void neverTheSamePictureTwiceInARow() {
        List<Integer> items = Arrays.asList(1, 2, 3);
        for (int seed = 0; seed < 200; seed++) {
            SlideshowOrder<Integer> order = new SlideshowOrder<>(items, new Random(seed));
            Integer previous = order.next();
            for (int i = 0; i < 30; i++) {
                Integer next = order.next();
                assertNotEquals(previous, next);
                previous = next;
            }
        }
    }

    @Test
    public void oneOrNoPictures() {
        assertNull(new SlideshowOrder<Integer>(Collections.emptyList(), new Random(1)).next());
        SlideshowOrder<Integer> one = new SlideshowOrder<>(Collections.singletonList(9), new Random(1));
        assertEquals(Integer.valueOf(9), one.next());
        assertEquals(Integer.valueOf(9), one.next());
    }

    @Test
    public void theCornerAlwaysChanges() {
        Random random = new Random(3);
        int corner = SlideshowOrder.nextCorner(-1, random);
        for (int i = 0; i < 500; i++) {
            int next = SlideshowOrder.nextCorner(corner, random);
            assertNotEquals(corner, next);
            assertEquals(true, next >= 0 && next <= 3);
            corner = next;
        }
    }
}
