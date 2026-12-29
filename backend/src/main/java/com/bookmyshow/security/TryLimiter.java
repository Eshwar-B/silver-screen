package com.bookmyshow.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Slows down password guessing and mass sign-ups.
 * The counts are in memory: a restart clears them, and each server would count for itself.
 */
@Component
public class TryLimiter {

    private record Tries(int count, Instant until) { }

    private final Map<String, Tries> tries = new ConcurrentHashMap<>();
    private final String clientIpHeader;

    public TryLimiter(@Value("${app.client-ip-header:}") String clientIpHeader) {
        this.clientIpHeader = clientIpHeader;
    }

    /** Counts one try, and refuses it when there were already {@code max} within the time window. */
    public void take(String key, int max, Duration window) {
        Instant now = Instant.now();
        Tries current = tries.compute(key, (k, old) -> old == null || !old.until().isAfter(now)
                ? new Tries(1, now.plus(window))
                : new Tries(Math.min(old.count() + 1, max + 1), old.until()));
        if (current.count() > max) {
            long minutes = (Duration.between(now, current.until()).toSeconds() + 59) / 60;
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many tries. Please wait "
                    + minutes + (minutes == 1 ? " minute" : " minutes") + " and try again.");
        }
    }

    public void giveBack(String key) {
        tries.computeIfPresent(key, (k, old) -> old.count() <= 1 ? null : new Tries(old.count() - 1, old.until()));
    }

    public void forget(String key) {
        tries.remove(key);
    }

    /**
     * The visitor's address. Behind a proxy the connection comes from the proxy, so the proxy must send
     * the address in a header that visitors cannot set themselves. X-Forwarded-For is not such a header.
     */
    public String addressOf(HttpServletRequest request) {
        String fromProxy = clientIpHeader.isBlank() ? null : request.getHeader(clientIpHeader);
        return fromProxy != null ? fromProxy : request.getRemoteAddr();
    }

    @Scheduled(fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
    void removeOldCounts() {
        Instant now = Instant.now();
        tries.values().removeIf(t -> !t.until().isAfter(now));
    }
}
