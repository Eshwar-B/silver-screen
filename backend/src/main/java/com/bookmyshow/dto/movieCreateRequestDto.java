package com.bookmyshow.dto;
import com.bookmyshow.entity.movieStatusEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
public class movieCreateRequestDto {
    @NotBlank @Size(max=150) private String title;
    @Size(max=1000) private String description;
    @NotNull @Min(1) private Integer durationMinutes;
    @NotBlank @Size(max=50) private String language;
    @NotBlank @Size(max=80) private String genre;
    @DecimalMin("0.0") @DecimalMax("10.0") private BigDecimal rating;
    @Size(max=500) private String trailerUrl;
    private LocalDate releaseDate;
    @Size(max=500) private String posterUrl;
    private movieStatusEnum status;
    @Valid private MovieDetails details;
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
    public MovieDetails getDetails(){return details;} public void setDetails(MovieDetails d){this.details=d;}
}
