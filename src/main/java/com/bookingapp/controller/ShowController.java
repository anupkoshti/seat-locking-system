package com.bookingapp.controller;

import com.bookingapp.dto.ShowDto;
import com.bookingapp.entity.Show;
import com.bookingapp.service.ShowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Show Controller - Handles show operations
 * 
 * Key endpoints:
 * 1. GET /shows - Get all shows
 * 2. GET /shows/{id} - Get show details
 * 3. GET /shows/movie/{movieId} - Get shows for a movie
 * 4. GET /shows/date/{date} - Get shows for a date
 */
@RestController
@RequestMapping("/api/shows")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ShowController {
    
    private final ShowService showService;
    
    /**
     * Get all shows with availability
     */
    @GetMapping
    public ResponseEntity<List<ShowDto>> getAllShows() {
        log.info("Fetching all shows");
        
        try {
            List<ShowDto> shows = showService.getAllShowsWithAvailability();
            return ResponseEntity.ok(shows);
        } catch (Exception e) {
            log.error("Error fetching shows", e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * Get show details
     */
    @GetMapping("/{showId}")
    public ResponseEntity<Show> getShow(@PathVariable Long showId) {
        log.info("Fetching show details for ID {}", showId);
        
        try {
            Optional<Show> show = showService.getShow(showId);
            
            if (show.isPresent()) {
                return ResponseEntity.ok(show.get());
            } else {
                return ResponseEntity.notFound().build();
            }
            
        } catch (Exception e) {
            log.error("Error fetching show {}", showId, e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * Get shows for a movie
     */
    @GetMapping("/movie/{movieId}")
    public ResponseEntity<List<ShowDto>> getShowsForMovie(@PathVariable Long movieId) {
        log.info("Fetching shows for movie {}", movieId);
        
        try {
            List<ShowDto> shows = showService.getShowsForMovie(movieId);
            return ResponseEntity.ok(shows);
        } catch (Exception e) {
            log.error("Error fetching shows for movie {}", movieId, e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * Get shows for a specific date
     */
    @GetMapping("/date/{date}")
    public ResponseEntity<List<ShowDto>> getShowsForDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        log.info("Fetching shows for date {}", date);
        
        try {
            List<ShowDto> shows = showService.getShowsForDate(date);
            return ResponseEntity.ok(shows);
        } catch (Exception e) {
            log.error("Error fetching shows for date {}", date, e);
            return ResponseEntity.internalServerError().build();
        }
    }
}