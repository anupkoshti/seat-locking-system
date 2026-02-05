package com.bookingapp.dto;

import com.bookingapp.entity.Show;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShowDto {
    
    private Long showId;
    private String movieTitle;
    private String theaterName;
    private String theaterLocation;
    private LocalDateTime showTime;
    private BigDecimal price;
    private long availableSeats;
    private long totalSeats;
    
    public static ShowDto fromShow(Show show, long availableSeats, long totalSeats) {
        return ShowDto.builder()
                .showId(show.getId())
                .movieTitle(show.getMovie().getTitle())
                .theaterName(show.getTheater().getName())
                .theaterLocation(show.getTheater().getLocation())
                .showTime(show.getShowTime())
                .price(show.getPrice())
                .availableSeats(availableSeats)
                .totalSeats(totalSeats)
                .build();
    }
}