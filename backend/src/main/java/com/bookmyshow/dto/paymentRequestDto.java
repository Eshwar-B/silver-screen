package com.bookmyshow.dto;

import com.bookmyshow.entity.paymentMethodEnum;
import jakarta.validation.constraints.NotNull;

public class paymentRequestDto {
    @NotNull private Long bookingId;
    @NotNull private paymentMethodEnum paymentMethod;
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public paymentMethodEnum getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(paymentMethodEnum paymentMethod) { this.paymentMethod = paymentMethod; }
}
