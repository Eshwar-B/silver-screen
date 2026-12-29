package com.bookmyshow.repository;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.entity.showStatusEnum;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
public interface showRepository extends JpaRepository<showEntity, Long> {
    /** Asks the database again instead of using the copy that this transaction already read. */
    @Query("select s.status from showEntity s where s.id = :id")
    showStatusEnum findStatus(Long id);
    @EntityGraph(attributePaths = {"movie", "screen.theatre"})
    List<showEntity> findByMovieIdAndShowStartTimeAfterAndStatusOrderByShowStartTime(Long movieId, LocalDateTime after, showStatusEnum status);
    @EntityGraph(attributePaths = {"movie", "screen.theatre"})
    List<showEntity> findByShowStartTimeAfterAndStatusOrderByShowStartTime(LocalDateTime after, showStatusEnum status);
    /** "except" is the show that is being changed, or 0 for a new one. */
    boolean existsByScreenIdAndStatusAndIdNotAndShowStartTimeBeforeAndShowEndTimeAfter(
            Long screenId, showStatusEnum status, Long except, LocalDateTime end, LocalDateTime start);

    /** Shows that are still to come or running now. */
    long countByMovieIdAndStatusAndShowEndTimeAfter(Long movieId, showStatusEnum status, LocalDateTime now);

    long countByScreenIdAndStatusAndShowEndTimeAfter(Long screenId, showStatusEnum status, LocalDateTime now);

    long countByScreenTheatreIdAndStatusAndShowEndTimeAfter(Long theatreId, showStatusEnum status, LocalDateTime now);
    List<showEntity> findByStatusAndShowEndTimeBefore(showStatusEnum status, LocalDateTime time);
}
