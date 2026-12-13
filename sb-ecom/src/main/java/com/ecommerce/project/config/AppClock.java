package com.ecommerce.project.config;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class AppClock {
    private final AtomicReference<Clock> delegate = new AtomicReference<>(Clock.systemUTC());

    public Instant now() {
        return delegate.get().instant();
    }

    public void setFixed(Instant instant) {
        delegate.set(Clock.fixed(instant, ZoneOffset.UTC));
    }

    public void resetSystemUtc() {
        delegate.set(Clock.systemUTC());
    }
}
