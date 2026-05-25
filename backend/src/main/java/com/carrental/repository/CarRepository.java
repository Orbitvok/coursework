package com.carrental.repository;

import com.carrental.entity.Car;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface CarRepository extends JpaRepository<Car, Long> {

    /**
     * Поиск автомобилей, доступных в заданный диапазон дат.
     * Авто считается недоступным, если есть бронирование, пересекающееся с интервалом,
     * со статусом PENDING_PAYMENT/CONFIRMED/ACTIVE,
     * либо есть открытый интервал статуса (REPAIR/WASHING/OUT_OF_SERVICE), пересекающийся с датами.
     */
    @Query("""
        SELECT c FROM Car c
        WHERE (:manufacturerId IS NULL OR c.model.manufacturer.id = :manufacturerId)
          AND (:bodyTypeId    IS NULL OR c.model.bodyType.id    = :bodyTypeId)
          AND (:minPrice      IS NULL OR c.pricePerDay >= :minPrice)
          AND (:maxPrice      IS NULL OR c.pricePerDay <= :maxPrice)
          AND c.currentStatus <> com.carrental.entity.CarStatus.OUT_OF_SERVICE
          AND NOT EXISTS (
              SELECT b.id FROM Booking b
              WHERE b.car = c
                AND b.status IN (
                    com.carrental.entity.BookingStatus.PENDING_PAYMENT,
                    com.carrental.entity.BookingStatus.CONFIRMED,
                    com.carrental.entity.BookingStatus.ACTIVE)
                AND b.startDate <= :endDate AND b.endDate >= :startDate
          )
          AND NOT EXISTS (
              SELECT i.id FROM CarStatusInterval i
              WHERE i.car = c
                AND i.status IN (
                    com.carrental.entity.CarStatus.REPAIR,
                    com.carrental.entity.CarStatus.WASHING,
                    com.carrental.entity.CarStatus.OUT_OF_SERVICE)
                AND i.startDate <= :endDateTimeEnd
                AND (i.endDate IS NULL OR i.endDate >= :startDateTimeStart)
          )
        """)
    List<Car> findAvailableCars(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("startDateTimeStart") java.time.LocalDateTime startDateTimeStart,
            @Param("endDateTimeEnd") java.time.LocalDateTime endDateTimeEnd,
            @Param("manufacturerId") Long manufacturerId,
            @Param("bodyTypeId") Long bodyTypeId,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice
    );
}
