package com.carrental.dto;

import com.carrental.entity.BookingStatus;
import com.carrental.entity.CarStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class CarStateResponse {
    private Long carId;
    private String description;
    private String licensePlate;
    private CarStatus currentStatus;
    private BigDecimal pricePerDay;
    private Integer mileageKm;

    private ActiveBookingDto activeBooking;
    private List<StatusIntervalDto> recentIntervals;

    @Data
    @Builder
    public static class ActiveBookingDto {
        private Long bookingId;
        private String clientName;
        private BookingStatus status;

        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate startDate;

        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate endDate;

        private BigDecimal totalAmount;
    }

    @Data
    @Builder
    public static class StatusIntervalDto {
        private Long id;
        private CarStatus status;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
        private LocalDateTime startDate;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
        private LocalDateTime endDate;

        private String note;
        private String createdBy;
    }
}
