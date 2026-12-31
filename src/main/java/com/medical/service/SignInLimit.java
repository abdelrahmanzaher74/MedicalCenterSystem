package com.medical.service;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Slows down someone who keeps guessing passwords or opening accounts: so many tries per window for each key. */
public final class SignInLimit {

    private static final int MAX_KEYS = 10_000;

    private final int tries;
    private final long windowMillis;
    private final LongSupplier clock;
    private final Map<String, Deque<Long>> used = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Deque<Long>> eldest) {
            return size() > MAX_KEYS;
        }
    };

    public SignInLimit(int tries, Duration window) {
        this(tries, window, System::currentTimeMillis);
    }

    SignInLimit(int tries, Duration window, LongSupplier clock) {
        this.tries = tries;
        this.windowMillis = window.toMillis();
        this.clock = clock;
    }

    /** Stops the request when this key has used all its tries. */
    public synchronized void check(String key) {
        Deque<Long> times = recent(key);
        if (times.size() >= tries) {
            throw new Problem(429, "too_many_tries", "Too many tries. Wait a few minutes and try again");
        }
    }

    public synchronized void count(String key) {
        recent(key).add(clock.getAsLong());
    }

    private Deque<Long> recent(String key) {
        Deque<Long> times = used.computeIfAbsent(key, k -> new ArrayDeque<>());
        while (!times.isEmpty() && times.peek() <= clock.getAsLong() - windowMillis) {
            times.remove();
        }
        return times;
    }
}
