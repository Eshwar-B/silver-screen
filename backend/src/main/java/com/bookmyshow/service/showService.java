package com.bookmyshow.service;
import com.bookmyshow.dto.*;
import com.bookmyshow.entity.*;
import com.bookmyshow.repository.*;
import com.bookmyshow.util.IndiaTime;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
@Service
@Transactional
public class showService {
    private final showRepository showRepository;
    private final movieRepository movieRepository;
    private final screenRepository screenRepository;
    private final seatRepository seatRepository;
    private final showSeatInventoryRepository inventoryRepository;
    public showService(showRepository sr, movieRepository mr, screenRepository sc,
                       seatRepository se, showSeatInventoryRepository ir){
        this.showRepository=sr; this.movieRepository=mr; this.screenRepository=sc;
        this.seatRepository=se; this.inventoryRepository=ir;
    }
    @CacheEvict(value="shows",allEntries=true)
    public showResponseDto create(showCreateRequestDto req){
        if(!req.getShowEndTime().isAfter(req.getShowStartTime()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"End time must be after start time");
        movieEntity movie=movieRepository.findById(req.getMovieId())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Movie not found"));
        screenEntity screen=screenRepository.findById(req.getScreenId())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Screen not found"));
        showEntity show=new showEntity();
        show.setMovie(movie); show.setScreen(screen);
        show.setShowStartTime(req.getShowStartTime()); show.setShowEndTime(req.getShowEndTime());
        show.setBasePrice(req.getBasePrice());
        show.setStatus(req.getStatus()!=null?req.getStatus():showStatusEnum.SCHEDULED);
        showEntity saved=showRepository.save(show);
        createSeatInventory(saved);
        return toDto(saved);
    }
    /** Booking locks these rows, so a show without them cannot be booked. */
    private void createSeatInventory(showEntity show){
        inventoryRepository.saveAll(seatRepository.findByScreenIdAndActiveTrue(show.getScreen().getId())
                .stream().map(seat->{
                    showSeatInventoryEntity row=new showSeatInventoryEntity();
                    row.setSeat(seat); row.setShow(show);
                    return row;
                }).toList());
    }
    public List<showResponseDto> getUpcomingByMovie(Long movieId){
        return showRepository.findByMovieIdAndShowStartTimeAfterAndStatus(movieId,IndiaTime.now(),showStatusEnum.SCHEDULED)
                .stream().map(this::toDto).toList();
    }
    public showResponseDto getById(Long id){
        return toDto(showRepository.findById(id)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Show not found")));
    }
    private showResponseDto toDto(showEntity s){
        showResponseDto d=new showResponseDto();
        d.setId(s.getId()); d.setMovieId(s.getMovie().getId()); d.setScreenId(s.getScreen().getId());
        d.setShowStartTime(s.getShowStartTime()); d.setShowEndTime(s.getShowEndTime());
        d.setBasePrice(s.getBasePrice()); d.setStatus(s.getStatus());
        d.setMovieTitle(s.getMovie().getTitle());
        d.setTheatreName(s.getScreen().getTheatre().getName());
        d.setScreenName(s.getScreen().getName());
        return d;
    }
}
