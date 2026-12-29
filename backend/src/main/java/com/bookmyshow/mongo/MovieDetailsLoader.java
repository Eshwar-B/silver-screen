package com.bookmyshow.mongo;

import com.bookmyshow.dto.MovieDetails;
import com.bookmyshow.entity.movieEntity;
import com.bookmyshow.repository.movieRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** Copies the movies that MongoDB does not know yet, with the details from movie-details.json. */
@Component
public class MovieDetailsLoader {

    private final Mongo mongo;
    private final MovieDetailsStore store;
    private final movieRepository movies;
    private final ObjectMapper json;
    private boolean loaded;

    public MovieDetailsLoader(Mongo mongo, MovieDetailsStore store, movieRepository movies, ObjectMapper json) {
        this.mongo = mongo;
        this.store = store;
        this.movies = movies;
        this.json = json;
    }

    /** Tries every minute until it worked once, because MongoDB may be slow or down while the app starts. */
    @Scheduled(initialDelay = 10, fixedDelay = 60, timeUnit = TimeUnit.SECONDS)
    void loadOnce() throws IOException {
        if (!loaded) loaded = !mongo.isSetUp() || load();
    }

    public boolean load() throws IOException {
        Map<Long, String> titles = movies.findAll().stream()
                .collect(Collectors.toMap(movieEntity::getId, movieEntity::getTitle));
        try (InputStream file = new ClassPathResource("movie-details.json").getInputStream()) {
            return store.addMissing(titles, json.readValue(file, new TypeReference<Map<String, MovieDetails>>() { }));
        }
    }
}
