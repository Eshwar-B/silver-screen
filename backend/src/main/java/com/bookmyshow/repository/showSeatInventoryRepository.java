package com.bookmyshow.repository;
import com.bookmyshow.entity.seatInventoryStatusEnum;
import com.bookmyshow.entity.showSeatInventoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface showSeatInventoryRepository extends JpaRepository<showSeatInventoryEntity, Long> {
    Optional<showSeatInventoryEntity> findByShowIdAndSeatId(Long showId, Long seatId);
    List<showSeatInventoryEntity> findByShowIdAndSeatIdIn(Long showId, Collection<Long> seatIds);
    List<showSeatInventoryEntity> findByShowId(Long showId);
    List<showSeatInventoryEntity> findByShowIdAndStatus(Long showId, seatInventoryStatusEnum status);

    /**
     * Bulk-release all LOCKED inventory records whose lock has expired.
     * Called periodically by SeatLockCleanupService.
     */
    @Modifying
    @Query("UPDATE showSeatInventoryEntity inv SET inv.status = :availableStatus, inv.lockExpiresAt = NULL, " +
           "inv.heldByBookingId = NULL " +
           "WHERE inv.status = :lockedStatus AND inv.lockExpiresAt IS NOT NULL AND inv.lockExpiresAt < :now")
    int releaseExpiredLocks(@Param("availableStatus") seatInventoryStatusEnum availableStatus,
                            @Param("lockedStatus") seatInventoryStatusEnum lockedStatus,
                            @Param("now") LocalDateTime now);
}
