package com.gathin.tvhome;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Fork philips-oled818: the slideshow screensaver's picture order. Every picture shows once, in a shuffled order,
 * before any repeats; a new round is shuffled again and never starts with the picture that ended the last one.
 */
final class SlideshowOrder<T> {
    private final List<T> items;
    private final Random random;
    private final List<T> round = new ArrayList<>();
    private int position;
    private T last;

    SlideshowOrder(List<T> items, Random random) {
        this.items = new ArrayList<>(items);
        this.random = random;
    }

    /** The next item, or null when there are none. */
    T next() {
        if (items.isEmpty()) return null;
        if (position >= round.size()) {
            round.clear();
            round.addAll(items);
            Collections.shuffle(round, random);
            if (round.size() > 1 && round.get(0).equals(last)) {
                Collections.swap(round, 0, 1 + random.nextInt(round.size() - 1));
            }
            position = 0;
        }
        last = round.get(position++);
        return last;
    }

    /** One of the four corners (0 top-left, 1 top-right, 2 bottom-right, 3 bottom-left), never {@code previous}. */
    static int nextCorner(int previous, Random random) {
        if (previous < 0 || previous > 3) return random.nextInt(4);
        return (previous + 1 + random.nextInt(3)) % 4;
    }
}
