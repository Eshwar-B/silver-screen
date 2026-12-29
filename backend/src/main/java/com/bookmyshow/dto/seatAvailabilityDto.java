package com.bookmyshow.dto;

import com.bookmyshow.entity.seatInventoryStatusEnum;
import com.bookmyshow.entity.seatTypeEnum;
import java.math.BigDecimal;

public class seatAvailabilityDto {
    private Long seatId;
    private String seatRow;
    private Integer seatNumber;
    private seatTypeEnum seatType;
    private seatInventoryStatusEnum status;
    private BigDecimal price;
    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }
    public String getSeatRow() { return seatRow; }
    public void setSeatRow(String seatRow) { this.seatRow = seatRow; }
    public Integer getSeatNumber() { return seatNumber; }
    public void setSeatNumber(Integer seatNumber) { this.seatNumber = seatNumber; }
    public seatTypeEnum getSeatType() { return seatType; }
    public void setSeatType(seatTypeEnum seatType) { this.seatType = seatType; }
    public seatInventoryStatusEnum getStatus() { return status; }
    public void setStatus(seatInventoryStatusEnum status) { this.status = status; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
}
