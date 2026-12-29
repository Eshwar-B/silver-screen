package com.bookmyshow.repository;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.entity.showStatusEnum;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
public interface showRepository extends JpaRepository<showEntity, Long> {
    @EntityGraph(attributePaths = {"movie", "screen.theatre"})
    List<showEntity> findByMovieIdAndShowStartTimeAfterAndStatusOrderByShowStartTime(Long movieId, LocalDateTime after, showStatusEnum status);
    @EntityGraph(attributePaths = {"movie", "screen.theatre"})
    List<showEntity> findByShowStartTimeAfterAndStatusOrderByShowStartTime(LocalDateTime after, showStatusEnum status);
    boolean existsByScreenIdAndStatusAndShowStartTimeBeforeAndShowEndTimeAfter(Long screenId, showStatusEnum status, LocalDateTime end, LocalDateTime start);
    List<showEntity> findByStatusAndShowEndTimeBefore(showStatusEnum status, LocalDateTime time);
}
