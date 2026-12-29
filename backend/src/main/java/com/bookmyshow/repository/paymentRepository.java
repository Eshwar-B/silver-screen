package com.bookmyshow.repository;
import com.bookmyshow.entity.paymentEntity;
import com.bookmyshow.entity.paymentStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
public interface paymentRepository extends JpaRepository<paymentEntity, Long> {
    Optional<paymentEntity> findByBookingId(Long bookingId);
    List<paymentEntity> findByBookingIdIn(Collection<Long> bookingIds);
    List<paymentEntity> findByPaymentStatus(paymentStatusEnum status);
}
