package com.bookmyshow.service;

import com.bookmyshow.dto.MovieDetails;
import com.bookmyshow.dto.movieCreateRequestDto;
import com.bookmyshow.dto.movieResponseDto;
import com.bookmyshow.entity.movieEntity;
import com.bookmyshow.entity.movieStatusEnum;
import com.bookmyshow.entity.showStatusEnum;
import com.bookmyshow.mongo.MovieDetailsStore;
import com.bookmyshow.repository.movieRepository;
import com.bookmyshow.repository.showRepository;
import com.bookmyshow.util.IndiaTime;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class movieService {

    private static final int MAX_SEARCH_LENGTH = 100;

    private final movieRepository movieRepository;
    private final showRepository showRepository;
    private final MovieDetailsStore detailsStore;

    public movieService(movieRepository movieRepository, showRepository showRepository, MovieDetailsStore detailsStore) {
        this.movieRepository = movieRepository;
        this.showRepository = showRepository;
        this.detailsStore = detailsStore;
    }

    @CacheEvict(value = "movies", allEntries = true)
    public movieResponseDto create(movieCreateRequestDto request) {
        movieEntity movie = new movieEntity();
        movie.setActive(true);
        MovieDetails details = request.getDetails() != null ? request.getDetails() : new MovieDetails(null, null, null);
        return save(movie, request, details);
    }

    @CacheEvict(value = "movies", allEntries = true)
    public movieResponseDto update(Long id, movieCreateRequestDto request) {
        movieEntity movie = find(id);
        MovieDetails details = request.getDetails() != null ? request.getDetails()
                : detailsStore.find(id).orElse(null);
        return save(movie, request, details);
    }

    /** Hides the movie. Old bookings and tickets still show it. */
    @CacheEvict(value = "movies", allEntries = true)
    public void remove(Long id) {
        movieEntity movie = find(id);
        long planned = showRepository.countByMovieIdAndStatusAndShowEndTimeAfter(id, showStatusEnum.SCHEDULED, IndiaTime.now());
        if (planned > 0) throw showService.stillPlanned("movie", planned);
        movie.setActive(false);
        movieRepository.save(movie);
    }

    private movieEntity find(Long id) {
        return movieRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Movie not found"));
    }

    private movieResponseDto save(movieEntity movie, movieCreateRequestDto request, MovieDetails details) {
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
        movieResponseDto saved = toDto(movieRepository.save(movie));
        if (details != null) saved.setDetails(detailsStore.save(saved.getId(), saved.getTitle(), details).orElse(null));
        return saved;
    }

    
    public List<movieResponseDto> getAllActive() {
        return movieRepository.findByActiveTrue().stream().map(this::toDto).toList();
    }

    
    public movieResponseDto getById(Long id) {
        movieEntity movie = find(id);
        movieResponseDto dto = toDto(movie);
        dto.setDetails(detailsStore.find(id).orElse(null));
        return dto;
    }

    /** Movies with the text in their title first, then those MongoDB finds by cast, director or a near spelling. */
    public List<movieResponseDto> searchMovies(String search, String language, String genre,
                                               BigDecimal minRating, String status) {
        movieStatusEnum statusEnum = status != null ? movieStatusEnum.valueOf(status) : null;
        String text = search != null && !search.isBlank() ? search.strip() : null;
        String lang = language != null && !language.isBlank() ? language : null;
        String kind = genre != null && !genre.isBlank() ? genre : null;

        Map<Long, movieEntity> found = new LinkedHashMap<>();
        movieRepository.searchMovies(text, lang, kind, minRating, statusEnum).forEach(m -> found.put(m.getId(), m));
        if (text != null && text.length() <= MAX_SEARCH_LENGTH) {
            List<Long> ids = detailsStore.search(text);
            if (!found.keySet().containsAll(ids)) {
                // MySQL applies the other filters; ids keeps the best match first
                movieRepository.searchMovies(null, lang, kind, minRating, statusEnum).stream()
                        .filter(m -> ids.contains(m.getId()))
                        .sorted(Comparator.comparing(m -> ids.indexOf(m.getId())))
                        .forEach(m -> found.putIfAbsent(m.getId(), m));
            }
        }
        return found.values().stream().map(this::toDto).toList();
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
