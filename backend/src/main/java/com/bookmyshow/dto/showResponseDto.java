package com.bookmyshow.dto;
import com.bookmyshow.entity.showStatusEnum;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public class showResponseDto {
    private Long id; private Long movieId; private Long screenId;
    private LocalDateTime showStartTime; private LocalDateTime showEndTime;
    private BigDecimal basePrice; private showStatusEnum status;
    private String movieTitle; private String theatreName; private String screenName;
    private Long theatreId; private String city;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getTheatreId(){return theatreId;} public void setTheatreId(Long t){this.theatreId=t;}
    public String getCity(){return city;} public void setCity(String c){this.city=c;}
    public Long getMovieId(){return movieId;} public void setMovieId(Long m){this.movieId=m;}
    public Long getScreenId(){return screenId;} public void setScreenId(Long s){this.screenId=s;}
    public LocalDateTime getShowStartTime(){return showStartTime;} public void setShowStartTime(LocalDateTime t){this.showStartTime=t;}
    public LocalDateTime getShowEndTime(){return showEndTime;} public void setShowEndTime(LocalDateTime t){this.showEndTime=t;}
    public BigDecimal getBasePrice(){return basePrice;} public void setBasePrice(BigDecimal b){this.basePrice=b;}
    public showStatusEnum getStatus(){return status;} public void setStatus(showStatusEnum s){this.status=s;}
    public String getMovieTitle(){return movieTitle;} public void setMovieTitle(String t){this.movieTitle=t;}
    public String getTheatreName(){return theatreName;} public void setTheatreName(String t){this.theatreName=t;}
    public String getScreenName(){return screenName;} public void setScreenName(String s){this.screenName=s;}
}
