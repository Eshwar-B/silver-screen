package com.bookmyshow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "booking_seats",
    uniqueConstraints = @UniqueConstraint(name = "uk_booking_seat", columnNames = {"booking_id", "seat_id"}))
public class bookingSeatEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false) private bookingEntity booking;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false) private seatEntity seat;
    @Column(name = "seat_price", nullable = false, precision = 10, scale = 2) private BigDecimal seatPrice;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;

    @PrePersist protected void onCreate() { this.createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public bookingEntity getBooking() { return booking; }
    public void setBooking(bookingEntity booking) { this.booking = booking; }
    public seatEntity getSeat() { return seat; }
    public void setSeat(seatEntity seat) { this.seat = seat; }
    public BigDecimal getSeatPrice() { return seatPrice; }
    public void setSeatPrice(BigDecimal seatPrice) { this.seatPrice = seatPrice; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
