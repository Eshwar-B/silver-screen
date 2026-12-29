package com.bookmyshow.service;

import com.bookmyshow.entity.seatInventoryStatusEnum;
import com.bookmyshow.repository.bookingRepository;
import com.bookmyshow.repository.showSeatInventoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Scheduled task that periodically releases EXPIRED seat locks.
 *
 * When a user selects seats but doesn't complete payment within
 * {@code SEAT_LOCK_MINUTES} (set in bookingService), those seats
 * remain LOCKED and unavailable to others. This cron job runs every
 * 60 seconds and releases expired locks back to AVAILABLE.
 *
 * This is the same approach used by BookMyShow/Paytm — temporary
 * locks with a background release process.
 */
@Service
public class SeatLockCleanupService {

    private static final Logger log = LoggerFactory.getLogger(SeatLockCleanupService.class);

    private final showSeatInventoryRepository inventoryRepository;
    private final bookingRepository bookingRepository;

    public SeatLockCleanupService(showSeatInventoryRepository inventoryRepository, bookingRepository bookingRepository) {
        this.inventoryRepository = inventoryRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Runs every 60 seconds and releases all LOCKED inventory records
     * whose lock_expires_at is in the past. Then closes unpaid bookings that hold no seats any more.
     */
    @Transactional
    @Scheduled(fixedRate = 60_000)
    public void releaseExpiredLocks() {
        LocalDateTime now = LocalDateTime.now();
        int released = inventoryRepository.releaseExpiredLocks(
                seatInventoryStatusEnum.AVAILABLE,
                seatInventoryStatusEnum.LOCKED,
                now
        );
        if (released > 0) {
            log.info("Released {} expired seat locks", released);
        }
        int expired = bookingRepository.expireUnpaid(now.minusMinutes(bookingService.SEAT_LOCK_MINUTES), now);
        if (expired > 0) {
            log.info("Closed {} bookings that were not paid in time", expired);
        }
    }
}
