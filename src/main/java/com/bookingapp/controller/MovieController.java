package com.bookingapp.controller;

import com.bookingapp.entity.Movie;
import com.bookingapp.repository.MovieRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

/**
 * Movie Controller - Handles movie operations
 * 
 * Key endpoints:
 * 1. GET /movies - Get all movies
 * 2. GET /movies/{id} - Get movie details
 * 3. GET /movies/search - Search movies
 * 4. GET /movies/genres - Get all genres
 */
@RestController
@RequestMapping("/api/movies")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class MovieController {
    
    private final MovieRepository movieRepository;
    
    /**
     * Get all movies
     */
    @GetMapping
    public ResponseEntity<List<Movie>> getAllMovies() {
        log.info("Fetching all movies");
        
        try {
            List<Movie> movies = movieRepository.findAll();
            return ResponseEntity.ok(movies);
        } catch (Exception e) {
            log.error("Error fetching movies", e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * Get movie details
     */
    @GetMapping("/{movieId}")
    public ResponseEntity<Movie> getMovie(@PathVariable Long movieId) {
        log.info("Fetching movie details for ID {}", movieId);
        
        try {
            Optional<Movie> movie = movieRepository.findById(movieId);
            
            if (movie.isPresent()) {
                return ResponseEntity.ok(movie.get());
            } else {
                return ResponseEntity.notFound().build();
            }
            
        } catch (Exception e) {
            log.error("Error fetching movie {}", movieId, e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * Search movies by title
     */
    @GetMapping("/search")
    public ResponseEntity<List<Movie>> searchMovies(@RequestParam String title) {
        log.info("Searching movies with title: {}", title);
        
        try {
            List<Movie> movies = movieRepository.findByTitleContainingIgnoreCase(title);
            return ResponseEntity.ok(movies);
        } catch (Exception e) {
            log.error("Error searching movies with title: {}", title, e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * Get movies by genre
     */
    @GetMapping("/genre/{genre}")
    public ResponseEntity<List<Movie>> getMoviesByGenre(@PathVariable String genre) {
        log.info("Fetching movies for genre: {}", genre);
        
        try {
            List<Movie> movies = movieRepository.findByGenreIgnoreCase(genre);
            return ResponseEntity.ok(movies);
        } catch (Exception e) {
            log.error("Error fetching movies for genre: {}", genre, e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * Get all genres
     */
    @GetMapping("/genres")
    public ResponseEntity<List<String>> getAllGenres() {
        log.info("Fetching all genres");
        
        try {
            List<String> genres = movieRepository.findAllGenres();
            return ResponseEntity.ok(genres);
        } catch (Exception e) {
            log.error("Error fetching genres", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}