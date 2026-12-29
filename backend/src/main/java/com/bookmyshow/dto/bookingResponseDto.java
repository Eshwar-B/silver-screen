package com.bookmyshow.dto;

import com.bookmyshow.entity.bookingStatusEnum;
import com.bookmyshow.entity.paymentStatusEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class bookingResponseDto {
    private Long id;
    private String bookingReference;
    private Long showId;
    private String movieTitle;
    private String theatreName;
    private String screenName;
    private LocalDateTime showStartTime;
    private LocalDateTime showEndTime;
    private List<SeatInfoDto> seats;
    private BigDecimal totalAmount;
    private bookingStatusEnum bookingStatus;
    /** Null while nobody has tried to pay. */
    private paymentStatusEnum paymentStatus;
    private LocalDateTime bookedAt;
    /** How long the seats are still held. Null when the booking cannot be paid for any more. */
    private Long secondsToPay;

    public static class SeatInfoDto {
        private Long seatId;
        private String seatRow;
        private Integer seatNumber;
        private String seatType;
        private BigDecimal price;

        public Long getSeatId() { return seatId; }
        public void setSeatId(Long seatId) { this.seatId = seatId; }
        public String getSeatRow() { return seatRow; }
        public void setSeatRow(String seatRow) { this.seatRow = seatRow; }
        public Integer getSeatNumber() { return seatNumber; }
        public void setSeatNumber(Integer seatNumber) { this.seatNumber = seatNumber; }
        public String getSeatType() { return seatType; }
        public void setSeatType(String seatType) { this.seatType = seatType; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBookingReference() { return bookingReference; }
    public void setBookingReference(String bookingReference) { this.bookingReference = bookingReference; }
    public Long getShowId() { return showId; }
    public void setShowId(Long showId) { this.showId = showId; }
    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }
    public String getTheatreName() { return theatreName; }
    public void setTheatreName(String theatreName) { this.theatreName = theatreName; }
    public String getScreenName() { return screenName; }
    public void setScreenName(String screenName) { this.screenName = screenName; }
    public LocalDateTime getShowStartTime() { return showStartTime; }
    public void setShowStartTime(LocalDateTime showStartTime) { this.showStartTime = showStartTime; }
    public LocalDateTime getShowEndTime() { return showEndTime; }
    public void setShowEndTime(LocalDateTime showEndTime) { this.showEndTime = showEndTime; }
    public List<SeatInfoDto> getSeats() { return seats; }
    public void setSeats(List<SeatInfoDto> seats) { this.seats = seats; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public bookingStatusEnum getBookingStatus() { return bookingStatus; }
    public paymentStatusEnum getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(paymentStatusEnum paymentStatus) { this.paymentStatus = paymentStatus; }
    public void setBookingStatus(bookingStatusEnum bookingStatus) { this.bookingStatus = bookingStatus; }
    public Long getSecondsToPay() { return secondsToPay; }
    public void setSecondsToPay(Long secondsToPay) { this.secondsToPay = secondsToPay; }

    public LocalDateTime getBookedAt() { return bookedAt; }
    public void setBookedAt(LocalDateTime bookedAt) { this.bookedAt = bookedAt; }
}
