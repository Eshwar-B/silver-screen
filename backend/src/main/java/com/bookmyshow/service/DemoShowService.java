package com.bookmyshow.service;

import com.bookmyshow.dto.showCreateRequestDto;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.entity.showStatusEnum;
import com.bookmyshow.repository.bookingRepository;
import com.bookmyshow.repository.showRepository;
import com.bookmyshow.util.IndiaTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Keeps a demo site full: shows that are over come back a few days later at the same time of day.
 * Off by default, because a real theatre plans its own shows.
 */
@Service
public class DemoShowService {

    private static final Logger log = LoggerFactory.getLogger(DemoShowService.class);
    /** The demo data fills three days, so moving by three keeps today and the next two days full. */
    static final int DAYS_AHEAD = 3;

    private final showRepository shows;
    private final bookingRepository bookings;
    private final showService showService;
    private final boolean enabled;

    public DemoShowService(showRepository shows, bookingRepository bookings, showService showService,
                           @Value("${app.demo.renew-shows:false}") boolean enabled) {
        this.shows = shows;
        this.bookings = bookings;
        this.showService = showService;
        this.enabled = enabled;
    }

    /** Also runs soon after the start, because a free server sleeps when nobody visits. */
    @Scheduled(initialDelay = 20, fixedDelay = 3600, timeUnit = TimeUnit.SECONDS)
    @Transactional
    @CacheEvict(value = "shows", allEntries = true)
    public void renewOnDemoSites() {
        if (enabled) renew();
    }

    @Transactional
    @CacheEvict(value = "shows", allEntries = true)
    public void renew() {
        LocalDateTime now = IndiaTime.now();
        List<showEntity> over = shows.findByStatusAndShowEndTimeBefore(showStatusEnum.SCHEDULED, now);
        if (over.isEmpty()) return;
        Set<Long> booked = bookings.findBookedShowIds();
        for (showEntity show : over) {
            if (!show.getMovie().getActive() || !show.getScreen().getActive()) { // removed by the admin
                show.setStatus(showStatusEnum.COMPLETED);
                continue;
            }
            LocalDateTime start = nextStart(show.getShowStartTime(), now);
            if (booked.contains(show.getId())) {
                // People see this show in My bookings, so it keeps its date and a copy takes its place
                showService.save(copyOf(show, start));
                show.setStatus(showStatusEnum.COMPLETED);
            } else {
                show.setShowEndTime(start.plus(length(show)));
                show.setShowStartTime(start);
            }
        }
        log.info("Demo: {} shows that were over are planned again", over.size());
    }

    static LocalDateTime nextStart(LocalDateTime start, LocalDateTime now) {
        long days = Math.max(0, Duration.between(start, now).toDays());
        return start.plusDays((days / DAYS_AHEAD + 1) * DAYS_AHEAD);
    }

    private static showCreateRequestDto copyOf(showEntity show, LocalDateTime start) {
        showCreateRequestDto copy = new showCreateRequestDto();
        copy.setMovieId(show.getMovie().getId());
        copy.setScreenId(show.getScreen().getId());
        copy.setShowStartTime(start);
        copy.setShowEndTime(start.plus(length(show)));
        copy.setBasePrice(show.getBasePrice());
        return copy;
    }

    private static Duration length(showEntity show) {
        return Duration.between(show.getShowStartTime(), show.getShowEndTime());
    }
}
