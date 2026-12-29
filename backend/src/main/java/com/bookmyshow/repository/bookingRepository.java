package com.bookmyshow.repository;
import com.bookmyshow.entity.bookingEntity;
import com.bookmyshow.entity.bookingStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import java.util.Set;
public interface bookingRepository extends JpaRepository<bookingEntity, Long> {
    Optional<bookingEntity> findByBookingReference(String bookingReference);
    List<bookingEntity> findByUserIdOrderByBookedAtDesc(Long userId);
    @Query("select distinct b.show.id from bookingEntity b")
    Set<Long> findBookedShowIds();
    long countByUserIdAndBookingStatus(Long userId, bookingStatusEnum bookingStatus);
}
