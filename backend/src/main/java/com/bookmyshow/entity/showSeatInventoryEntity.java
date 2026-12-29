package com.bookmyshow.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "show_seat_inventory",
    uniqueConstraints = @UniqueConstraint(name = "uk_show_seat", columnNames = {"seat_id", "show_id"}))
public class showSeatInventoryEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false) private seatEntity seat;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id", nullable = false) private showEntity show;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private seatInventoryStatusEnum status = seatInventoryStatusEnum.AVAILABLE;
    @Column(name = "lock_expires_at") private LocalDateTime lockExpiresAt;
    /** The booking that locked or bought this seat; null while the seat is available. */
    @Column(name = "booking_id") private Long heldByBookingId;
    @Version @Column(nullable = false) private Long version;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;

    @PrePersist protected void onCreate() { this.updatedAt = LocalDateTime.now(); }
    @PreUpdate  protected void onUpdate() { this.updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public seatEntity getSeat() { return seat; }
    public void setSeat(seatEntity seat) { this.seat = seat; }
    public showEntity getShow() { return show; }
    public void setShow(showEntity show) { this.show = show; }
    public seatInventoryStatusEnum getStatus() { return status; }
    public void setStatus(seatInventoryStatusEnum status) { this.status = status; }
    public LocalDateTime getLockExpiresAt() { return lockExpiresAt; }
    public void setLockExpiresAt(LocalDateTime lockExpiresAt) { this.lockExpiresAt = lockExpiresAt; }
    public Long getHeldByBookingId() { return heldByBookingId; }
    public void setHeldByBookingId(Long heldByBookingId) { this.heldByBookingId = heldByBookingId; }
    public Long getVersion() { return version; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public boolean isHeldBy(Long bookingId) {
        return status != seatInventoryStatusEnum.AVAILABLE && bookingId.equals(heldByBookingId);
    }

    /** True while the booking's lock on this seat has not run out. */
    public boolean isLockedBy(Long bookingId, LocalDateTime now) {
        return status == seatInventoryStatusEnum.LOCKED && isHeldBy(bookingId)
                && lockExpiresAt != null && lockExpiresAt.isAfter(now);
    }

    public void release() {
        this.status = seatInventoryStatusEnum.AVAILABLE;
        this.lockExpiresAt = null;
        this.heldByBookingId = null;
    }
}
