package com.bookmyshow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "movies")
public class movieEntity extends baseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 150) private String title;
    @Column(length = 1000) private String description;
    @Column(name = "duration_minutes", nullable = false) private Integer durationMinutes;
    @Column(nullable = false, length = 50) private String language;
    @Column(nullable = false, length = 80) private String genre;
    @Column(precision = 3, scale = 1) private BigDecimal rating;
    @Column(name = "trailer_url", length = 500) private String trailerUrl;
    @Column(name = "release_date") private LocalDate releaseDate;
    @Column(name = "poster_url", length = 500) private String posterUrl;
    @Column(name = "banner_url", length = 500) private String bannerUrl;
    @Column(name = "thumbnail_url", length = 500) private String thumbnailUrl;
    @Enumerated(EnumType.STRING) @Column(name = "status", length = 20) private movieStatusEnum status = movieStatusEnum.NOW_SHOWING;
    @Column(nullable = false) private Boolean active = true;

    // New image fields getters/setters
    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String bannerUrl) { this.bannerUrl = bannerUrl; }
    public String getThumbnailUrl() { return thumbnailUrl; }
    public void setThumbnailUrl(String thumbnailUrl) { this.thumbnailUrl = thumbnailUrl; }



    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }
    public BigDecimal getRating() { return rating; }
    public void setRating(BigDecimal rating) { this.rating = rating; }
    public String getTrailerUrl() { return trailerUrl; }
    public void setTrailerUrl(String trailerUrl) { this.trailerUrl = trailerUrl; }
    public LocalDate getReleaseDate() { return releaseDate; }
    public void setReleaseDate(LocalDate releaseDate) { this.releaseDate = releaseDate; }
    public String getPosterUrl() { return posterUrl; }
    public void setPosterUrl(String posterUrl) { this.posterUrl = posterUrl; }
    public movieStatusEnum getStatus() { return status; }
    public void setStatus(movieStatusEnum status) { this.status = status; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
