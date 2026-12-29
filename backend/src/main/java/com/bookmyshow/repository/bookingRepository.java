package com.bookmyshow.repository;
import com.bookmyshow.entity.bookingEntity;
import com.bookmyshow.entity.bookingStatusEnum;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
public interface bookingRepository extends JpaRepository<bookingEntity, Long> {
    Optional<bookingEntity> findByBookingReference(String bookingReference);
    @EntityGraph(attributePaths = {"show.movie", "show.screen.theatre"})
    List<bookingEntity> findByUserIdOrderByBookedAtDescIdDesc(Long userId, Pageable page);
    /** Other steps on the same booking wait until this transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from bookingEntity b where b.id = :id")
    Optional<bookingEntity> findForUpdate(Long id);
    /** The show's bookings that are paid or can still be paid. Locked, so a payment waits or has already ended. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from bookingEntity b where b.show.id = :showId and b.bookingStatus in"
            + " (com.bookmyshow.entity.bookingStatusEnum.INITIATED, com.bookmyshow.entity.bookingStatusEnum.CONFIRMED) order by b.id")
    List<bookingEntity> findOpenForUpdate(Long showId);

    boolean existsByShowIdAndBookingStatusIn(Long showId, Collection<bookingStatusEnum> statuses);

    @Modifying
    @Query("update bookingEntity b set b.bookingStatus = com.bookmyshow.entity.bookingStatusEnum.EXPIRED, b.updatedAt = :now"
            + " where b.bookingStatus = com.bookmyshow.entity.bookingStatusEnum.INITIATED and b.bookedAt < :before"
            + " and not exists (select 1 from showSeatInventoryEntity i where i.heldByBookingId = b.id"
            + " and i.status = com.bookmyshow.entity.seatInventoryStatusEnum.LOCKED)")
    int expireUnpaid(LocalDateTime before, LocalDateTime now);
    @Query("select distinct b.show.id from bookingEntity b")
    Set<Long> findBookedShowIds();
    long countByUserIdAndBookingStatus(Long userId, bookingStatusEnum bookingStatus);
}
