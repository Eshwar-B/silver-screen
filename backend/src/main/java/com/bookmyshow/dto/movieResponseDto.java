package com.bookmyshow.dto;
import com.bookmyshow.entity.movieStatusEnum;
import java.math.BigDecimal;
import java.time.LocalDate;
public class movieResponseDto {
    private Long id; private String title; private String description; private Integer durationMinutes;
    private String language; private String genre; private BigDecimal rating; private String trailerUrl;
    private LocalDate releaseDate; private String posterUrl; private String bannerUrl; private String thumbnailUrl;

    public String getBannerUrl(){return bannerUrl;}
    public void setBannerUrl(String bannerUrl){this.bannerUrl=bannerUrl;}
    public String getThumbnailUrl(){return thumbnailUrl;}
    public void setThumbnailUrl(String thumbnailUrl){this.thumbnailUrl=thumbnailUrl;} private movieStatusEnum status; private Boolean active;
    /** Only filled for a single movie, and null when MongoDB is off or has nothing */
    private MovieDetails details;
    public MovieDetails getDetails(){return details;} public void setDetails(MovieDetails d){this.details=d;}
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public String getTitle(){return title;} public void setTitle(String t){this.title=t;}
    public String getDescription(){return description;} public void setDescription(String d){this.description=d;}
    public Integer getDurationMinutes(){return durationMinutes;} public void setDurationMinutes(Integer d){this.durationMinutes=d;}
    public String getLanguage(){return language;} public void setLanguage(String l){this.language=l;}
    public String getGenre(){return genre;} public void setGenre(String g){this.genre=g;}
    public BigDecimal getRating(){return rating;} public void setRating(BigDecimal r){this.rating=r;}
    public String getTrailerUrl(){return trailerUrl;} public void setTrailerUrl(String t){this.trailerUrl=t;}
    public LocalDate getReleaseDate(){return releaseDate;} public void setReleaseDate(LocalDate r){this.releaseDate=r;}
    public String getPosterUrl(){return posterUrl;} public void setPosterUrl(String p){this.posterUrl=p;}
    public movieStatusEnum getStatus(){return status;} public void setStatus(movieStatusEnum s){this.status=s;}
    public Boolean getActive(){return active;} public void setActive(Boolean a){this.active=a;}
}
