package com.bookmyshow.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Money by the day it was paid, and full seats by the day of the show.
 *
 * @param revenue  paid and not given back
 * @param refunded given back, or about to be
 */
public record SalesReport(LocalDate from, LocalDate to, long bookings, long seats, BigDecimal revenue, BigDecimal refunded,
                          List<MovieSales> movies, List<DaySales> days,
                          long shows, long seatsSoldForShows, long seatsInShows, List<ShowSales> fullestShows) {

    public record MovieSales(Long movieId, String title, long bookings, long seats, BigDecimal revenue) {}

    public record DaySales(LocalDate day, long bookings, BigDecimal revenue) {}

    public record ShowSales(Long showId, String movie, String theatre, String screen, LocalDateTime start, long sold, long seats) {}
}
