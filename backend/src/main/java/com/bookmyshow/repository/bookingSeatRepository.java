package com.bookmyshow.repository;
import com.bookmyshow.entity.bookingSeatEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
public interface bookingSeatRepository extends JpaRepository<bookingSeatEntity, Long> {
    @EntityGraph(attributePaths = "seat")
    List<bookingSeatEntity> findByBookingId(Long bookingId);
    @EntityGraph(attributePaths = "seat")
    List<bookingSeatEntity> findByBookingIdIn(Collection<Long> bookingIds);
    @Query("select count(s) from bookingSeatEntity s where s.booking.user.id = :userId"
            + " and s.booking.bookingStatus = com.bookmyshow.entity.bookingStatusEnum.INITIATED"
            + " and s.booking.bookedAt > :since")
    long countUnpaidSeats(Long userId, LocalDateTime since);
}
