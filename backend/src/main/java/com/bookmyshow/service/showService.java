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
    private final bookingRepository bookingRepository;
    public showService(showRepository sr, movieRepository mr, screenRepository sc,
                       seatRepository se, showSeatInventoryRepository ir, bookingRepository br){
        this.showRepository=sr; this.movieRepository=mr; this.screenRepository=sc;
        this.seatRepository=se; this.inventoryRepository=ir; this.bookingRepository=br;
    }
    @CacheEvict(value="shows",allEntries=true)
    public showResponseDto create(showCreateRequestDto req){
        check(req,0L);
        return save(req);
    }

    /** The seats and prices of a booked show must not change under the people who booked it. */
    @CacheEvict(value="shows",allEntries=true)
    public showResponseDto update(Long id, showCreateRequestDto req){
        showEntity show=showRepository.findById(id)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Show not found"));
        if(show.getStatus()!=showStatusEnum.SCHEDULED||!show.getShowStartTime().isAfter(IndiaTime.now()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Only a show that is still to come can be changed");
        if(bookingRepository.existsByShowIdAndBookingStatusIn(id,List.of(bookingStatusEnum.INITIATED,bookingStatusEnum.CONFIRMED)))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"People have booked this show, so it can only be cancelled");
        if(!show.getScreen().getId().equals(req.getScreenId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"A show cannot move to another screen. Cancel it and add a new one.");
        check(req,id);
        show.setMovie(findMovie(req.getMovieId()));
        show.setShowStartTime(req.getShowStartTime()); show.setShowEndTime(req.getShowEndTime());
        show.setBasePrice(req.getBasePrice());
        return toDto(show);
    }

    static ResponseStatusException stillPlanned(String what, long shows){
        return new ResponseStatusException(HttpStatus.CONFLICT,"This "+what+" still has "+shows
                +(shows==1?" planned show. Cancel it first.":" planned shows. Cancel them first."));
    }

    private void check(showCreateRequestDto req, Long except){
        if(!req.getShowEndTime().isAfter(req.getShowStartTime()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"End time must be after start time");
        if(!req.getShowStartTime().isAfter(IndiaTime.now()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"The show must start in the future");
        if(showRepository.existsByScreenIdAndStatusAndIdNotAndShowStartTimeBeforeAndShowEndTimeAfter(
                req.getScreenId(),showStatusEnum.SCHEDULED,except,req.getShowEndTime(),req.getShowStartTime()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Another show is on this screen at that time");
        if(!findMovie(req.getMovieId()).getActive())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"This movie was removed");
        if(!findScreen(req.getScreenId()).getActive())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"This screen was removed");
    }
    private movieEntity findMovie(Long id){
        return movieRepository.findById(id)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Movie not found"));
    }
    private screenEntity findScreen(Long id){
        return screenRepository.findById(id)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Screen not found"));
    }

    /** Without the checks above, for demo shows: some of them share a screen at the same time. */
    @CacheEvict(value="shows",allEntries=true)
    public showResponseDto save(showCreateRequestDto req){
        showEntity show=new showEntity();
        show.setMovie(findMovie(req.getMovieId())); show.setScreen(findScreen(req.getScreenId()));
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
        return showRepository.findByMovieIdAndShowStartTimeAfterAndStatusOrderByShowStartTime(movieId,IndiaTime.now(),showStatusEnum.SCHEDULED)
                .stream().map(this::toDto).toList();
    }

    /** Every upcoming show, for the page that lists them all. */
    public List<showResponseDto> getUpcoming(){
        return showRepository.findByShowStartTimeAfterAndStatusOrderByShowStartTime(IndiaTime.now(),showStatusEnum.SCHEDULED)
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
        d.setTheatreId(s.getScreen().getTheatre().getId());
        d.setTheatreName(s.getScreen().getTheatre().getName());
        d.setCity(s.getScreen().getTheatre().getCity());
        d.setScreenName(s.getScreen().getName());
        return d;
    }
}
