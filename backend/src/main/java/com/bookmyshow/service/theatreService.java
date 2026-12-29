package com.bookmyshow.service;
import com.bookmyshow.dto.*;
import com.bookmyshow.entity.showStatusEnum;
import com.bookmyshow.entity.theatreEntity;
import com.bookmyshow.repository.screenRepository;
import com.bookmyshow.repository.showRepository;
import com.bookmyshow.repository.theatreRepository;
import com.bookmyshow.util.IndiaTime;
import org.springframework.cache.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
@Service
public class theatreService {
    private final theatreRepository theatreRepository;
    private final screenRepository screenRepository;
    private final showRepository showRepository;
    public theatreService(theatreRepository r, screenRepository sc, showRepository sh){
        this.theatreRepository=r; this.screenRepository=sc; this.showRepository=sh;
    }
    @CacheEvict(value="theatres",allEntries=true)
    public theatreResponseDto create(theatreCreateRequestDto req){
        theatreEntity t=new theatreEntity();
        t.setActive(true);
        return save(t,req);
    }
    @CacheEvict(value="theatres",allEntries=true)
    public theatreResponseDto update(Long id, theatreCreateRequestDto req){return save(find(id),req);}

    /** Hides the theatre and its screens. Old bookings and tickets still show them. */
    @Transactional
    @CacheEvict(value="theatres",allEntries=true)
    public void remove(Long id){
        theatreEntity t=find(id);
        long planned=showRepository.countByScreenTheatreIdAndStatusAndShowEndTimeAfter(id,showStatusEnum.SCHEDULED,IndiaTime.now());
        if(planned>0) throw showService.stillPlanned("theatre",planned);
        screenRepository.findByTheatreIdAndActiveTrue(id).forEach(screen->screen.setActive(false));
        t.setActive(false);
        theatreRepository.save(t);
    }
    public List<theatreResponseDto> getAll(){
        return theatreRepository.findByActiveTrueOrderByCityAscNameAsc().stream().map(this::toDto).toList();
    }
    private theatreResponseDto save(theatreEntity t, theatreCreateRequestDto req){
        t.setName(req.getName().strip()); t.setCity(req.getCity().strip()); t.setAddress(req.getAddress().strip());
        return toDto(theatreRepository.save(t));
    }
    private theatreEntity find(Long id){
        return theatreRepository.findById(id)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Theatre not found"));
    }
    @Cacheable(value="theatres",key="#city")
    public List<theatreResponseDto> getByCity(String city){
        return theatreRepository.findByCityAndActiveTrue(city).stream().map(this::toDto).toList();
    }
    public theatreResponseDto getById(Long id){
        return toDto(find(id));
    }
    private theatreResponseDto toDto(theatreEntity t){
        theatreResponseDto d=new theatreResponseDto();
        d.setId(t.getId()); d.setName(t.getName()); d.setCity(t.getCity()); d.setAddress(t.getAddress()); d.setActive(t.getActive());
        return d;
    }
}
