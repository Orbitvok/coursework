package com.carrental.service;

import com.carrental.dto.AnalyticsReportResponse;
import com.carrental.entity.Booking;
import com.carrental.entity.BookingStatus;
import com.carrental.entity.Car;
import com.carrental.exception.ApiException;
import com.carrental.repository.BookingRepository;
import com.carrental.repository.CarRepository;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final BookingRepository bookingRepository;
    private final CarRepository carRepository;

    private static final List<BookingStatus> PAID_STATUSES = List.of(
            BookingStatus.CONFIRMED,
            BookingStatus.ACTIVE,
            BookingStatus.COMPLETED
    );

    @Transactional(readOnly = true)
    public AnalyticsReportResponse buildReport(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            from = LocalDate.now().withDayOfMonth(1);
            to = LocalDate.now();
        }
        if (to.isBefore(from)) {
            throw ApiException.badRequest("Дата окончания не может быть раньше даты начала");
        }
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toDt = to.atTime(java.time.LocalTime.MAX);

        BigDecimal totalRevenue = bookingRepository.sumRevenue(
                List.of(BookingStatus.CONFIRMED, BookingStatus.ACTIVE, BookingStatus.COMPLETED), fromDt, toDt);
        BigDecimal pendingRevenue = bookingRepository.sumRevenue(
                List.of(BookingStatus.PENDING_PAYMENT), fromDt, toDt);

        long total = bookingRepository.countByStatus(BookingStatus.COMPLETED)
                + bookingRepository.countByStatus(BookingStatus.ACTIVE)
                + bookingRepository.countByStatus(BookingStatus.CONFIRMED);
        long active = bookingRepository.countByStatus(BookingStatus.ACTIVE)
                + bookingRepository.countByStatus(BookingStatus.CONFIRMED);
        long completed = bookingRepository.countByStatus(BookingStatus.COMPLETED);

        List<Booking> inPeriod = bookingRepository.findInPeriod(PAID_STATUSES, fromDt, toDt);
        double avgDays = inPeriod.isEmpty() ? 0.0
                : inPeriod.stream().mapToInt(Booking::getRentalDays).average().orElse(0.0);

        long periodDays = Math.max(1, ChronoUnit.DAYS.between(from, to) + 1);
        long fleetSize = Math.max(1, carRepository.count());
        long totalRentDays = inPeriod.stream().mapToLong(Booking::getRentalDays).sum();
        double utilization = (double) totalRentDays / (periodDays * fleetSize) * 100.0;

        List<Object[]> topRows = bookingRepository.findTopCars(PAID_STATUSES, fromDt, toDt);
        List<AnalyticsReportResponse.TopCarItem> topItems = new ArrayList<>();
        Map<Long, Car> carCache = new HashMap<>();
        for (int i = 0; i < Math.min(3, topRows.size()); i++) {
            Long carId = (Long) topRows.get(i)[0];
            Long count = (Long) topRows.get(i)[1];
            Car car = carCache.computeIfAbsent(carId,
                    id -> carRepository.findById(id).orElse(null));
            String desc = car == null ? ("Car #" + carId)
                    : car.getModel().getManufacturer().getName()
                    + " " + car.getModel().getName()
                    + " (" + car.getLicensePlate() + ")";
            topItems.add(AnalyticsReportResponse.TopCarItem.builder()
                    .carId(carId)
                    .description(desc)
                    .bookingsCount(count)
                    .build());
        }

        return AnalyticsReportResponse.builder()
                .period(from.format(DATE_FMT) + " — " + to.format(DATE_FMT))
                .totalRevenue(totalRevenue == null ? BigDecimal.ZERO : totalRevenue)
                .expectedRevenue(pendingRevenue == null ? BigDecimal.ZERO : pendingRevenue)
                .totalBookings(total)
                .activeBookings(active)
                .completedBookings(completed)
                .averageRentalDays(round(avgDays))
                .utilizationRate(round(utilization))
                .topCars(topItems)
                .build();
    }

    public byte[] exportToExcel(AnalyticsReportResponse report) throws IOException {
        try (Workbook wb = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = wb.createSheet("Отчёт");
            CellStyle header = wb.createCellStyle();
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            header.setFont(headerFont);

            int rowIdx = 0;
            createKV(sheet, rowIdx++, "Отчёт за период", report.getPeriod(), header);
            createKV(sheet, rowIdx++, "Общая выручка (₽)", report.getTotalRevenue().toPlainString(), header);
            createKV(sheet, rowIdx++, "Ожидаемая выручка (₽)", report.getExpectedRevenue().toPlainString(), header);
            createKV(sheet, rowIdx++, "Всего бронирований", String.valueOf(report.getTotalBookings()), header);
            createKV(sheet, rowIdx++, "Активные", String.valueOf(report.getActiveBookings()), header);
            createKV(sheet, rowIdx++, "Завершённые", String.valueOf(report.getCompletedBookings()), header);
            createKV(sheet, rowIdx++, "Средняя длительность аренды (дней)",
                    String.valueOf(report.getAverageRentalDays()), header);
            createKV(sheet, rowIdx++, "Коэффициент загрузки (%)",
                    String.valueOf(report.getUtilizationRate()), header);
            rowIdx++;

            Row topHdr = sheet.createRow(rowIdx++);
            org.apache.poi.ss.usermodel.Cell c1 = topHdr.createCell(0);
            c1.setCellValue("Топ автомобилей"); c1.setCellStyle(header);
            org.apache.poi.ss.usermodel.Cell c2 = topHdr.createCell(1);
            c2.setCellValue("Кол-во бронирований"); c2.setCellStyle(header);
            for (AnalyticsReportResponse.TopCarItem item : report.getTopCars()) {
                Row r = sheet.createRow(rowIdx++);
                r.createCell(0).setCellValue(item.getDescription());
                r.createCell(1).setCellValue(item.getBookingsCount());
            }

            sheet.setColumnWidth(0, 12000);
            sheet.setColumnWidth(1, 8000);

            wb.write(out);
            return out.toByteArray();
        }
    }

    public byte[] exportToPdf(AnalyticsReportResponse report) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             PdfWriter writer = new PdfWriter(out);
             PdfDocument pdf = new PdfDocument(writer);
             Document doc = new Document(pdf)) {

            doc.add(new Paragraph("Аналитический отчёт")
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontSize(18));
            doc.add(new Paragraph("Период: " + report.getPeriod()).setFontSize(11));

            Table table = new Table(UnitValue.createPercentArray(new float[]{2, 1}))
                    .useAllAvailableWidth();
            addRow(table, "Общая выручка (₽)", report.getTotalRevenue().toPlainString());
            addRow(table, "Ожидаемая выручка (₽)", report.getExpectedRevenue().toPlainString());
            addRow(table, "Всего бронирований", String.valueOf(report.getTotalBookings()));
            addRow(table, "Активные", String.valueOf(report.getActiveBookings()));
            addRow(table, "Завершённые", String.valueOf(report.getCompletedBookings()));
            addRow(table, "Средняя длительность аренды (дней)", String.valueOf(report.getAverageRentalDays()));
            addRow(table, "Коэффициент загрузки (%)", String.valueOf(report.getUtilizationRate()));
            doc.add(table);

            doc.add(new Paragraph("Топ автомобилей").setFontSize(14));
            Table topTable = new Table(UnitValue.createPercentArray(new float[]{3, 1}))
                    .useAllAvailableWidth();
            topTable.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Автомобиль")));
            topTable.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Бронирований")));
            for (AnalyticsReportResponse.TopCarItem it : report.getTopCars()) {
                topTable.addCell(new com.itextpdf.layout.element.Cell().add(new Paragraph(it.getDescription())));
                topTable.addCell(new com.itextpdf.layout.element.Cell()
                        .add(new Paragraph(String.valueOf(it.getBookingsCount()))));
            }
            doc.add(topTable);

            doc.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось сформировать PDF", e);
        }
    }

    private void createKV(Sheet sheet, int row, String key, String value, CellStyle headerStyle) {
        Row r = sheet.createRow(row);
        org.apache.poi.ss.usermodel.Cell c1 = r.createCell(0);
        c1.setCellValue(key);
        c1.setCellStyle(headerStyle);
        r.createCell(1).setCellValue(value);
    }

    private void addRow(Table table, String key, String value) {
        table.addCell(new com.itextpdf.layout.element.Cell().add(new Paragraph(key)));
        table.addCell(new com.itextpdf.layout.element.Cell().add(new Paragraph(value)));
    }

    private double round(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
