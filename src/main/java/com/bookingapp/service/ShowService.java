package com.bookingapp.service;

import com.bookingapp.dto.ShowDto;
import com.bookingapp.entity.Show;
import com.bookingapp.repository.ShowRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShowService {
    
    private final ShowRepository showRepository;
    private final SeatService seatService;
    
    /**
     * Get all shows with seat availability
     */
    @Transactional(readOnly = true)
    public List<ShowDto> getAllShowsWithAvailability() {
        log.debug("Fetching all shows with availability");
        
        List<Show> shows = showRepository.findByShowTimeBetween(
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(30) // Next 30 days
        );
        
        return shows.stream()
                .map(this::convertToShowDto)
                .collect(Collectors.toList());
    }
    
    /**
     * Get show details
     */
    @Transactional(readOnly = true)
    public Optional<Show> getShow(Long showId) {
        return showRepository.findById(showId);
    }
    
    /**
     * Get shows for a movie
     */
    @Transactional(readOnly = true)
    public List<ShowDto> getShowsForMovie(Long movieId) {
        log.debug("Fetching shows for movie {}", movieId);
        
        List<Show> shows = showRepository.findByMovieIdAndShowTimeAfter(
                movieId, 
                LocalDateTime.now()
        );
        
        return shows.stream()
                .map(this::convertToShowDto)
                .collect(Collectors.toList());
    }
    
    /**
     * Get shows for a specific date
     */
    @Transactional(readOnly = true)
    public List<ShowDto> getShowsForDate(LocalDate date) {
        log.debug("Fetching shows for date {}", date);
        
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.atTime(23, 59, 59);
        
        List<Show> shows = showRepository.findByShowTimeBetween(startOfDay, endOfDay);
        
        return shows.stream()
                .map(this::convertToShowDto)
                .collect(Collectors.toList());
    }
    
    private ShowDto convertToShowDto(Show show) {
        long availableSeats = seatService.getAvailableSeatCount(show.getId());
        long totalSeats = show.getTheater().getTotalSeats();
        
        return ShowDto.fromShow(show, availableSeats, totalSeats);
    }
}