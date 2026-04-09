package com.bookmyshow.bookingservice.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Redis-based Seat Locking Service
 *
 * Key pattern:  seat:lock:{showId}:{seatId}  →  value: bookingId
 * TTL:          5 minutes (configurable via seat.lock.ttl.seconds)
 *
 * Flow:
 *  1. User selects seats → lockSeats()  (prevents double-booking during payment)
 *  2a. Payment SUCCESS  → releaseSeatLock() (cleanup, seats already BOOKED in DB)
 *  2b. Payment FAILURE  → releaseSeatLock() (cleanup, seats reverted to AVAILABLE)
 *  3. TTL expiry        → Redis auto-removes key; scheduled job releases seats in DB
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeatLockService {

    private final StringRedisTemplate redisTemplate;

    @Value("${seat.lock.ttl.seconds:300}")
    private long seatLockTtlSeconds;

    private static final String LOCK_PREFIX = "seat:lock:";

    // ─────────────────────────────────────────────────────────────
    //  Lock seats for a booking (returns true if ALL seats locked)
    // ─────────────────────────────────────────────────────────────

    /**
     * Attempts to lock all requested seats atomically.
     * Uses SET NX (set-if-not-exists) — first writer wins.
     *
     * @return true if ALL seats locked successfully, false if any seat already locked
     */
    public boolean lockSeats(Long showId, List<Long> seatIds, Long bookingId) {
        List<String> lockedKeys = new java.util.ArrayList<>();

        for (Long seatId : seatIds) {
            String key = buildKey(showId, seatId);
            Boolean acquired = redisTemplate.opsForValue()
                    .setIfAbsent(key, String.valueOf(bookingId), Duration.ofSeconds(seatLockTtlSeconds));

            if (Boolean.TRUE.equals(acquired)) {
                lockedKeys.add(key);
                log.debug("🔒 Seat locked | key={} | bookingId={} | ttl={}s", key, bookingId, seatLockTtlSeconds);
            } else {
                // Seat already locked by another booking — rollback all acquired locks
                String existingOwner = redisTemplate.opsForValue().get(key);
                log.warn("⚠️  Seat {} (show={}) already locked by bookingId={}. Rolling back {} acquired locks.",
                        seatId, showId, existingOwner, lockedKeys.size());
                releaseKeys(lockedKeys);
                return false;
            }
        }

        log.info("✅ All {} seats locked for showId={} | bookingId={} | TTL={}s",
                seatIds.size(), showId, bookingId, seatLockTtlSeconds);
        return true;
    }

    // ─────────────────────────────────────────────────────────────
    //  Check if a seat is currently locked
    // ─────────────────────────────────────────────────────────────

    public boolean isSeatLocked(Long showId, Long seatId) {
        return redisTemplate.hasKey(buildKey(showId, seatId));
    }

    public String getLockOwner(Long showId, Long seatId) {
        return redisTemplate.opsForValue().get(buildKey(showId, seatId));
    }

    public long getRemainingTtl(Long showId, Long seatId) {
        Long ttl = redisTemplate.getExpire(buildKey(showId, seatId), TimeUnit.SECONDS);
        return ttl != null ? ttl : -1;
    }

    // ─────────────────────────────────────────────────────────────
    //  Release locks after payment (success or failure)
    // ─────────────────────────────────────────────────────────────

    public void releaseSeatLock(Long showId, List<Long> seatIds) {
        List<String> keys = seatIds.stream()
                .map(seatId -> buildKey(showId, seatId))
                .toList();
        releaseKeys(keys);
        log.info("🔓 Released {} seat locks for showId={}", seatIds.size(), showId);
    }

    // ─────────────────────────────────────────────────────────────
    //  Get all lock info for a show (useful for debugging/admin)
    // ─────────────────────────────────────────────────────────────

    public java.util.Map<String, String> getShowLocks(Long showId) {
        java.util.Set<String> keys = redisTemplate.keys(LOCK_PREFIX + showId + ":*");
        java.util.Map<String, String> locks = new java.util.HashMap<>();
        if (keys != null) {
            keys.forEach(key -> {
                String val = redisTemplate.opsForValue().get(key);
                if (val != null) locks.put(key, val);
            });
        }
        return locks;
    }

    // ─────────────────────────────────────────────────────────────
    //  Helpers
    // ─────────────────────────────────────────────────────────────

    private String buildKey(Long showId, Long seatId) {
        return LOCK_PREFIX + showId + ":" + seatId;
    }

    private void releaseKeys(List<String> keys) {
        if (!keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}
