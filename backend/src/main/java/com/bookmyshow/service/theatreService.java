package com.bookmyshow.service;
import com.bookmyshow.dto.*;
import com.bookmyshow.entity.theatreEntity;
import com.bookmyshow.repository.theatreRepository;
import org.springframework.cache.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
@Service
public class theatreService {
    private final theatreRepository theatreRepository;
    public theatreService(theatreRepository r){this.theatreRepository=r;}
    @CacheEvict(value="theatres",allEntries=true)
    public theatreResponseDto create(theatreCreateRequestDto req){
        theatreEntity t=new theatreEntity();
        t.setName(req.getName()); t.setCity(req.getCity()); t.setAddress(req.getAddress()); t.setActive(true);
        return toDto(theatreRepository.save(t));
    }
    @Cacheable(value="theatres",key="#city")
    public List<theatreResponseDto> getByCity(String city){
        return theatreRepository.findByCityAndActiveTrue(city).stream().map(this::toDto).toList();
    }
    public theatreResponseDto getById(Long id){
        return toDto(theatreRepository.findById(id)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Theatre not found")));
    }
    private theatreResponseDto toDto(theatreEntity t){
        theatreResponseDto d=new theatreResponseDto();
        d.setId(t.getId()); d.setName(t.getName()); d.setCity(t.getCity()); d.setAddress(t.getAddress()); d.setActive(t.getActive());
        return d;
    }
}
