package com.bookmyshow.repository;

import com.bookmyshow.entity.movieEntity;
import com.bookmyshow.entity.movieStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface movieRepository extends JpaRepository<movieEntity, Long> {
    List<movieEntity> findByActiveTrue();

    @Query("SELECT m FROM movieEntity m WHERE m.active = true AND " +
           "(:search IS NULL OR LOWER(m.title) LIKE LOWER(CONCAT('%', :search, '%'))) AND " +
           "(:language IS NULL OR m.language = :language) AND " +
           "(:genre IS NULL OR m.genre = :genre) AND " +
           "(:minRating IS NULL OR m.rating >= :minRating) AND " +
           "(:status IS NULL OR m.status = :status)")
    List<movieEntity> searchMovies(@Param("search") String search,
                                   @Param("language") String language,
                                   @Param("genre") String genre,
                                   @Param("minRating") BigDecimal minRating,
                                   @Param("status") movieStatusEnum status);

    List<movieEntity> findByActiveTrueAndLanguage(String language);
    List<movieEntity> findByActiveTrueAndGenre(String genre);
}
