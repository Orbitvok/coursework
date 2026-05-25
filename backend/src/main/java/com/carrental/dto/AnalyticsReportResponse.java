package com.carrental.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class AnalyticsReportResponse {
    private String period;
    private BigDecimal totalRevenue;
    private BigDecimal expectedRevenue;
    private Long totalBookings;
    private Long activeBookings;
    private Long completedBookings;
    private Double averageRentalDays;
    private Double utilizationRate;
    private List<TopCarItem> topCars;

    @Data
    @Builder
    public static class TopCarItem {
        private Long carId;
        private String description;
        private Long bookingsCount;
    }
}
