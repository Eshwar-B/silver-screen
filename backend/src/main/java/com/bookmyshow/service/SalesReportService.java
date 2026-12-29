package com.bookmyshow.service;

import com.bookmyshow.dto.SalesReport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** The admin's numbers. The database adds them up, so no booking is loaded one by one. */
@Service
public class SalesReportService {

    private static final int MAX_DAYS = 366;
    private static final int FULLEST_SHOWS = 20;

    private static final String PAID = " from paymentEntity p join p.booking b"
            + " where p.paymentStatus in (%s) and p.paidAt >= :from and p.paidAt < :until";
    private static final String SUCCESS = PAID.formatted("com.bookmyshow.entity.paymentStatusEnum.SUCCESS");
    private static final String GIVEN_BACK = PAID.formatted(
            "com.bookmyshow.entity.paymentStatusEnum.REFUND_PENDING, com.bookmyshow.entity.paymentStatusEnum.REFUNDED");

    private final EntityManager db;

    public SalesReportService(EntityManager db) {
        this.db = db;
    }

    @Transactional(readOnly = true)
    public SalesReport report(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The last day must not be before the first");
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose " + MAX_DAYS + " days at most");
        }

        List<SalesReport.MovieSales> movies = query(SalesReport.MovieSales.class, from, to,
                "select new com.bookmyshow.dto.SalesReport$MovieSales(m.id, m.title, count(distinct b.id), count(s.id), sum(s.seatPrice))"
                        + " from bookingSeatEntity s join s.booking b join b.show.movie m, paymentEntity p"
                        + " where p.booking = b and p.paymentStatus = com.bookmyshow.entity.paymentStatusEnum.SUCCESS"
                        + " and p.paidAt >= :from and p.paidAt < :until"
                        + " group by m.id, m.title order by sum(s.seatPrice) desc, m.title").getResultList();
        List<SalesReport.DaySales> days = query(SalesReport.DaySales.class, from, to,
                "select new com.bookmyshow.dto.SalesReport$DaySales(cast(p.paidAt as LocalDate), count(p.id), sum(p.amount))"
                        + SUCCESS + " group by cast(p.paidAt as LocalDate) order by cast(p.paidAt as LocalDate)").getResultList();
        BigDecimal refunded = query(BigDecimal.class, from, to,
                "select coalesce(sum(p.amount), 0)" + GIVEN_BACK).getSingleResult();

        String planned = " sh.status <> com.bookmyshow.entity.showStatusEnum.CANCELLED"
                + " and sh.showStartTime >= :from and sh.showStartTime < :until";
        String sold = " from bookingSeatEntity s join s.booking b join b.show sh join sh.movie m join sh.screen sc join sc.theatre t"
                + " where b.bookingStatus = com.bookmyshow.entity.bookingStatusEnum.CONFIRMED and" + planned;
        List<SalesReport.ShowSales> fullest = query(SalesReport.ShowSales.class, from, to,
                "select new com.bookmyshow.dto.SalesReport$ShowSales(sh.id, m.title, t.name, sc.name, sh.showStartTime,"
                        + " count(s.id), cast(sc.totalRows * sc.totalSeatsPerRow as long))" + sold
                        + " group by sh.id, m.title, t.name, sc.name, sh.showStartTime, sc.totalRows, sc.totalSeatsPerRow"
                        + " order by count(s.id) desc, sh.showStartTime").setMaxResults(FULLEST_SHOWS).getResultList();
        long seatsSold = query(Long.class, from, to, "select count(s.id)" + sold).getSingleResult();
        Object[] all = query(Object[].class, from, to, "select count(sh.id), coalesce(sum(sc.totalRows * sc.totalSeatsPerRow), 0)"
                + " from showEntity sh join sh.screen sc where" + planned).getSingleResult();

        return new SalesReport(from, to,
                movies.stream().mapToLong(SalesReport.MovieSales::bookings).sum(),
                movies.stream().mapToLong(SalesReport.MovieSales::seats).sum(),
                movies.stream().map(SalesReport.MovieSales::revenue).reduce(BigDecimal.ZERO, BigDecimal::add),
                refunded, movies, days,
                ((Number) all[0]).longValue(), seatsSold, ((Number) all[1]).longValue(), fullest);
    }

    private <T> TypedQuery<T> query(Class<T> type, LocalDate from, LocalDate to, String jpql) {
        return db.createQuery(jpql, type)
                .setParameter("from", from.atStartOfDay())
                .setParameter("until", to.plusDays(1).atStartOfDay());
    }
}
