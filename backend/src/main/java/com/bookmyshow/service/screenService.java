package com.bookmyshow.service;

import com.bookmyshow.dto.screenCreateRequestDto;
import com.bookmyshow.dto.screenResponseDto;
import com.bookmyshow.dto.seatAvailabilityDto;
import com.bookmyshow.entity.*;
import com.bookmyshow.exception.ResourceNotFoundException;
import com.bookmyshow.repository.*;
import com.bookmyshow.util.IndiaTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class screenService {

    private static final Logger log = LoggerFactory.getLogger(screenService.class);

    private final screenRepository screenRepository;
    private final theatreRepository theatreRepository;
    private final seatRepository seatRepository;
    private final showSeatInventoryRepository inventoryRepository;
    private final showRepository showRepository;

    public screenService(screenRepository screenRepository,
                         theatreRepository theatreRepository,
                         seatRepository seatRepository,
                         showSeatInventoryRepository inventoryRepository,
                         showRepository showRepository) {
        this.screenRepository = screenRepository;
        this.theatreRepository = theatreRepository;
        this.seatRepository = seatRepository;
        this.inventoryRepository = inventoryRepository;
        this.showRepository = showRepository;
    }

    @Transactional
    public screenResponseDto createScreen(screenCreateRequestDto request) {
        theatreEntity theatre = theatreRepository.findById(request.getTheatreId())
                .orElseThrow(() -> new ResourceNotFoundException("Theatre not found: " + request.getTheatreId()));

        screenEntity screen = new screenEntity();
        screen.setTheatre(theatre);
        screen.setName(request.getName());
        screen.setTotalRows(request.getTotalRows());
        screen.setTotalSeatsPerRow(request.getTotalSeatsPerRow());
        screen.setActive(true);
        screenEntity saved = screenRepository.save(screen);

        // Auto-generate seats: rows A, B, C... with PREMIUM for first 2 rows, RECLINER for last row
        autoGenerateSeats(saved, request.getTotalRows(), request.getTotalSeatsPerRow());
        log.info("Created screen {} with {} seats", saved.getName(), request.getTotalRows() * request.getTotalSeatsPerRow());
        return toDto(saved);
    }

    @Transactional
    public screenResponseDto rename(Long id, String name) {
        screenEntity screen = find(id);
        screen.setName(name.strip());
        return toDto(screen);
    }

    /** Hides the screen. Old bookings and tickets still show it. */
    @Transactional
    public void remove(Long id) {
        screenEntity screen = find(id);
        long planned = showRepository.countByScreenIdAndStatusAndShowEndTimeAfter(id, showStatusEnum.SCHEDULED, IndiaTime.now());
        if (planned > 0) throw showService.stillPlanned("screen", planned);
        screen.setActive(false);
    }

    private screenEntity find(Long id) {
        return screenRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Screen not found: " + id));
    }

    private void autoGenerateSeats(screenEntity screen, int totalRows, int seatsPerRow) {
        List<seatEntity> seats = new ArrayList<>();
        for (int row = 0; row < totalRows; row++) {
            char rowChar = (char) ('A' + row);
            seatTypeEnum type;
            if (row < 2) type = seatTypeEnum.RECLINER;
            else if (row < totalRows / 2) type = seatTypeEnum.PREMIUM;
            else type = seatTypeEnum.REGULAR;

            for (int num = 1; num <= seatsPerRow; num++) {
                seatEntity seat = new seatEntity();
                seat.setScreen(screen);
                seat.setSeatRow(String.valueOf(rowChar));
                seat.setSeatNumber(num);
                seat.setSeatType(type);
                seat.setActive(true);
                seats.add(seat);
            }
        }
        seatRepository.saveAll(seats);
    }

    /** Not cached: it changes with every booking, and takes two short queries. */
    public List<seatAvailabilityDto> getSeatAvailability(Long showId, Long screenId) {
        List<seatEntity> seats = seatRepository.findByScreenIdAndActiveTrue(screenId);
        Map<Long, seatInventoryStatusEnum> status = inventoryRepository.findByShowId(showId).stream()
                .collect(Collectors.toMap(row -> row.getSeat().getId(), showSeatInventoryEntity::getStatus));
        return seats.stream().map(seat -> {
            seatAvailabilityDto dto = new seatAvailabilityDto();
            dto.setSeatId(seat.getId());
            dto.setSeatRow(seat.getSeatRow());
            dto.setSeatNumber(seat.getSeatNumber());
            dto.setSeatType(seat.getSeatType());
            dto.setStatus(status.getOrDefault(seat.getId(), seatInventoryStatusEnum.AVAILABLE));
            dto.setPrice(BigDecimal.ZERO); // Price shown after show selected
            return dto;
        }).toList();
    }

    public List<screenResponseDto> getByTheatre(Long theatreId) {
        return screenRepository.findByTheatreIdAndActiveTrue(theatreId)
                .stream().map(this::toDto).toList();
    }

    private screenResponseDto toDto(screenEntity screen) {
        screenResponseDto dto = new screenResponseDto();
        dto.setId(screen.getId());
        dto.setTheatreId(screen.getTheatre().getId());
        dto.setTheatreName(screen.getTheatre().getName());
        dto.setName(screen.getName());
        dto.setTotalRows(screen.getTotalRows());
        dto.setTotalSeatsPerRow(screen.getTotalSeatsPerRow());
        dto.setActive(screen.getActive());
        return dto;
    }
}
