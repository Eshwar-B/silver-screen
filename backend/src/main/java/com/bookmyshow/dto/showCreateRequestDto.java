package com.bookmyshow.dto;
import com.bookmyshow.entity.showStatusEnum;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public class showCreateRequestDto {
    @NotNull private Long movieId;
    @NotNull private Long screenId;
    @NotNull private LocalDateTime showStartTime;
    @NotNull private LocalDateTime showEndTime;
    @NotNull @DecimalMin(value="0.0",inclusive=false) private BigDecimal basePrice;
    private showStatusEnum status;
    public Long getMovieId(){return movieId;} public void setMovieId(Long m){this.movieId=m;}
    public Long getScreenId(){return screenId;} public void setScreenId(Long s){this.screenId=s;}
    public LocalDateTime getShowStartTime(){return showStartTime;} public void setShowStartTime(LocalDateTime t){this.showStartTime=t;}
    public LocalDateTime getShowEndTime(){return showEndTime;} public void setShowEndTime(LocalDateTime t){this.showEndTime=t;}
    public BigDecimal getBasePrice(){return basePrice;} public void setBasePrice(BigDecimal b){this.basePrice=b;}
    public showStatusEnum getStatus(){return status;} public void setStatus(showStatusEnum s){this.status=s;}
}
