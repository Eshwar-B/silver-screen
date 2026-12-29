package com.bookmyshow.dto;

import com.bookmyshow.entity.paymentMethodEnum;
import com.bookmyshow.entity.paymentStatusEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class paymentResponseDto {
    private Long id;
    private Long bookingId;
    private String bookingReference;
    private paymentMethodEnum paymentMethod;
    private paymentStatusEnum paymentStatus;
    private String transactionReference;
    private BigDecimal amount;
    private LocalDateTime paidAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public String getBookingReference() { return bookingReference; }
    public void setBookingReference(String bookingReference) { this.bookingReference = bookingReference; }
    public paymentMethodEnum getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(paymentMethodEnum paymentMethod) { this.paymentMethod = paymentMethod; }
    public paymentStatusEnum getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(paymentStatusEnum paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
}
