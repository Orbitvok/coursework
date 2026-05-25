package com.carrental.repository;

import com.carrental.entity.CarStatus;
import com.carrental.entity.CarStatusInterval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CarStatusIntervalRepository extends JpaRepository<CarStatusInterval, Long> {

    @Query("""
        SELECT i FROM CarStatusInterval i
        WHERE i.car.id = :carId AND i.endDate IS NULL
        ORDER BY i.startDate DESC
        """)
    Optional<CarStatusInterval> findOpenInterval(@Param("carId") Long carId);

    @Query("""
        SELECT i FROM CarStatusInterval i
        WHERE i.car.id = :carId
          AND i.startDate <= :now
          AND (i.endDate IS NULL OR i.endDate >= :now)
        ORDER BY i.startDate DESC
        """)
    List<CarStatusInterval> findActiveAt(
            @Param("carId") Long carId,
            @Param("now") LocalDateTime now
    );

    List<CarStatusInterval> findByCarIdOrderByStartDateDesc(Long carId);

    @Query("""
        SELECT i FROM CarStatusInterval i
        WHERE i.car.id = :carId
          AND i.status = :status
          AND i.startDate <= :end
          AND (i.endDate IS NULL OR i.endDate >= :start)
        """)
    List<CarStatusInterval> findOverlapping(
            @Param("carId") Long carId,
            @Param("status") CarStatus status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );
}
