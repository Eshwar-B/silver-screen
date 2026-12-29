package com.bookmyshow.service;

import com.bookmyshow.dto.movieCreateRequestDto;
import com.bookmyshow.dto.movieResponseDto;
import com.bookmyshow.entity.movieEntity;
import com.bookmyshow.entity.movieStatusEnum;
import com.bookmyshow.repository.movieRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class movieService {

    private final movieRepository movieRepository;

    public movieService(movieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    @CacheEvict(value = "movies", allEntries = true)
    public movieResponseDto create(movieCreateRequestDto request) {
        movieEntity movie = new movieEntity();
        movie.setTitle(request.getTitle());
        movie.setDescription(request.getDescription());
        movie.setDurationMinutes(request.getDurationMinutes());
        movie.setLanguage(request.getLanguage());
        movie.setGenre(request.getGenre());
        movie.setRating(request.getRating());
        movie.setTrailerUrl(request.getTrailerUrl());
        movie.setReleaseDate(request.getReleaseDate());
        movie.setPosterUrl(request.getPosterUrl());
        movie.setStatus(request.getStatus() != null ? request.getStatus() : movieStatusEnum.NOW_SHOWING);
        movie.setActive(true);
        return toDto(movieRepository.save(movie));
    }

    
    public List<movieResponseDto> getAllActive() {
        return movieRepository.findByActiveTrue().stream().map(this::toDto).toList();
    }

    
    public movieResponseDto getById(Long id) {
        movieEntity movie = movieRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Movie not found"));
        return toDto(movie);
    }

    
    public List<movieResponseDto> searchMovies(String search, String language, String genre,
                                               BigDecimal minRating, String status) {
        movieStatusEnum statusEnum = status != null ? movieStatusEnum.valueOf(status) : null;
        return movieRepository.searchMovies(
                search != null && !search.isBlank() ? search : null,
                language != null && !language.isBlank() ? language : null,
                genre != null && !genre.isBlank() ? genre : null,
                minRating,
                statusEnum
        ).stream().map(this::toDto).toList();
    }

    private movieResponseDto toDto(movieEntity movie) {
        movieResponseDto dto = new movieResponseDto();
        dto.setId(movie.getId());
        dto.setTitle(movie.getTitle());
        dto.setDescription(movie.getDescription());
        dto.setDurationMinutes(movie.getDurationMinutes());
        dto.setLanguage(movie.getLanguage());
        dto.setGenre(movie.getGenre());
        dto.setRating(movie.getRating());
        dto.setTrailerUrl(movie.getTrailerUrl());
        dto.setReleaseDate(movie.getReleaseDate());
        dto.setPosterUrl(movie.getPosterUrl());
        dto.setStatus(movie.getStatus());
        dto.setActive(movie.getActive());
        return dto;
    }
}
