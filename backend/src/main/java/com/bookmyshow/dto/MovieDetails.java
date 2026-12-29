package com.bookmyshow.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

/** The people behind a movie, stored in MongoDB. */
public record MovieDetails(
        @Size(max = 50) List<@Size(max = 100) String> directors,
        @Size(max = 50) List<@Size(max = 100) String> cast,
        @Size(max = 50) List<@Size(max = 100) String> music
) {
    public MovieDetails {
        directors = directors == null ? List.of() : List.copyOf(directors);
        cast = cast == null ? List.of() : List.copyOf(cast);
        music = music == null ? List.of() : List.copyOf(music);
    }
}
