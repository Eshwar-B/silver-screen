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

    /** Pairs of booking id and the moment its first seat is given up. */
    @Query("select i.heldByBookingId, min(i.lockExpiresAt) from showSeatInventoryEntity i where i.show.id in :showIds"
            + " and i.heldByBookingId in :bookingIds and i.status = com.bookmyshow.entity.seatInventoryStatusEnum.LOCKED"
            + " group by i.heldByBookingId")
    List<Object[]> findHoldEnds(@Param("showIds") Collection<Long> showIds, @Param("bookingIds") Collection<Long> bookingIds);

    /** Frees every seat. The new version makes a booking that is being made at this moment start again. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update showSeatInventoryEntity i set i.status = com.bookmyshow.entity.seatInventoryStatusEnum.AVAILABLE,"
            + " i.lockExpiresAt = null, i.heldByBookingId = null, i.version = i.version + 1, i.updatedAt = :now where i.show.id = :showId")
    void releaseAll(@Param("showId") Long showId, @Param("now") LocalDateTime now);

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
