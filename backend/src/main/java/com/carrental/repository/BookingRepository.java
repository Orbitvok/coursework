package com.carrental.repository;

import com.carrental.entity.Booking;
import com.carrental.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByClientIdOrderByCreatedAtDesc(Long clientId);

    @Query("""
        SELECT b FROM Booking b
        WHERE b.car.id = :carId
          AND b.status IN :statuses
          AND b.startDate <= :endDate
          AND b.endDate >= :startDate
        """)
    List<Booking> findOverlappingBookings(
            @Param("carId") Long carId,
            @Param("statuses") Collection<BookingStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    List<Booking> findByStatusOrderByCreatedAtDesc(BookingStatus status);

    long countByStatus(BookingStatus status);

    @Query("""
        SELECT COALESCE(SUM(b.totalAmount), 0)
        FROM Booking b
        WHERE b.status IN :statuses
          AND b.createdAt >= :from
          AND b.createdAt <= :to
        """)
    java.math.BigDecimal sumRevenue(
            @Param("statuses") Collection<BookingStatus> statuses,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("""
        SELECT b.car.id, COUNT(b)
        FROM Booking b
        WHERE b.status IN :statuses
          AND b.createdAt >= :from
          AND b.createdAt <= :to
        GROUP BY b.car.id
        ORDER BY COUNT(b) DESC
        """)
    List<Object[]> findTopCars(
            @Param("statuses") Collection<BookingStatus> statuses,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("""
        SELECT b FROM Booking b
        WHERE b.status IN :statuses
          AND b.createdAt >= :from
          AND b.createdAt <= :to
        """)
    List<Booking> findInPeriod(
            @Param("statuses") Collection<BookingStatus> statuses,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
}
