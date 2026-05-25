package com.carrental.service;

import com.carrental.converter.BookingConverter;
import com.carrental.dto.BookingResponse;
import com.carrental.dto.CreateBookingRequest;
import com.carrental.entity.*;
import com.carrental.exception.ApiException;
import com.carrental.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final CarRepository carRepository;
    private final ExtraServiceRepository extraServiceRepository;
    private final PaymentRepository paymentRepository;
    private final AccountRepository accountRepository;
    private final CarStatusIntervalRepository statusIntervalRepository;
    private final AccountService accountService;
    private final CurrentUserService currentUserService;
    private final BookingConverter bookingConverter;

    private static final List<BookingStatus> ACTIVE_STATUSES = List.of(
            BookingStatus.PENDING_PAYMENT,
            BookingStatus.CONFIRMED,
            BookingStatus.ACTIVE
    );

    @Transactional
    public BookingResponse create(CreateBookingRequest request) {
        User client = currentUserService.getCurrentUser();

        LocalDate start = request.getStartDate();
        LocalDate end = request.getEndDate();
        if (start == null || end == null) {
            throw ApiException.badRequest("Даты обязательны");
        }
        if (end.isBefore(start)) {
            throw ApiException.badRequest("Дата окончания не может быть раньше даты начала");
        }
        if (start.isBefore(LocalDate.now())) {
            throw ApiException.badRequest("Дата начала не может быть в прошлом");
        }

        Car car = carRepository.findById(request.getCarId())
                .orElseThrow(() -> ApiException.notFound("Автомобиль не найден"));

        if (car.getCurrentStatus() == CarStatus.OUT_OF_SERVICE) {
            throw ApiException.conflict("Автомобиль выведен из эксплуатации");
        }

        List<Booking> overlapping = bookingRepository.findOverlappingBookings(
                car.getId(), ACTIVE_STATUSES, start, end);
        if (!overlapping.isEmpty()) {
            throw ApiException.conflict("Автомобиль уже забронирован на указанные даты");
        }

        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.atTime(java.time.LocalTime.MAX);
        for (CarStatus blocking : List.of(CarStatus.REPAIR, CarStatus.WASHING, CarStatus.OUT_OF_SERVICE)) {
            if (!statusIntervalRepository.findOverlapping(car.getId(), blocking, startDt, endDt).isEmpty()) {
                throw ApiException.conflict("Автомобиль недоступен в указанный период (статус: " + blocking + ")");
            }
        }

        Set<ExtraService> extras = new HashSet<>();
        BigDecimal extrasPerDay = BigDecimal.ZERO;
        if (request.getExtraServiceIds() != null) {
            for (Long extraId : request.getExtraServiceIds()) {
                ExtraService extra = extraServiceRepository.findById(extraId)
                        .orElseThrow(() -> ApiException.notFound("Доп. услуга не найдена: " + extraId));
                if (!extra.isActive()) {
                    throw ApiException.badRequest("Доп. услуга недоступна: " + extra.getName());
                }
                extras.add(extra);
                extrasPerDay = extrasPerDay.add(extra.getPricePerDay());
            }
        }

        long days = ChronoUnit.DAYS.between(start, end) + 1;
        BigDecimal rentalDays = BigDecimal.valueOf(days);
        BigDecimal baseAmount = car.getPricePerDay().multiply(rentalDays);
        BigDecimal extrasAmount = extrasPerDay.multiply(rentalDays);
        BigDecimal totalAmount = baseAmount.add(extrasAmount);

        Account account = accountRepository.findByUserId(client.getId())
                .orElseThrow(() -> ApiException.notFound("Счёт клиента не найден"));
        if (account.getBalance().compareTo(totalAmount) < 0) {
            throw ApiException.badRequest("Недостаточно средств на счёте. Баланс: "
                    + account.getBalance() + " ₽, требуется: " + totalAmount + " ₽");
        }

        Booking booking = Booking.builder()
                .car(car)
                .client(client)
                .startDate(start)
                .endDate(end)
                .rentalDays((int) days)
                .baseAmount(baseAmount)
                .extrasAmount(extrasAmount)
                .totalAmount(totalAmount)
                .status(BookingStatus.CONFIRMED)
                .extraServices(extras)
                .build();
        booking = bookingRepository.save(booking);

        accountService.withdraw(account, totalAmount, booking,
                "Оплата брони #" + booking.getId() + " (" + car.getLicensePlate() + ")");

        Payment payment = Payment.builder()
                .booking(booking)
                .amount(totalAmount)
                .status(PaymentStatus.COMPLETED)
                .paidAt(LocalDateTime.now())
                .build();
        paymentRepository.save(payment);

        CarStatusInterval reservedInterval = CarStatusInterval.builder()
                .car(car)
                .status(CarStatus.RESERVED)
                .startDate(startDt)
                .endDate(endDt)
                .booking(booking)
                .createdBy(client)
                .note("Бронирование клиентом")
                .build();
        statusIntervalRepository.save(reservedInterval);

        return bookingConverter.convert(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings() {
        User client = currentUserService.getCurrentUser();
        return bookingRepository.findByClientIdOrderByCreatedAtDesc(client.getId()).stream()
                .map(bookingConverter::convert)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAll().stream()
                .map(bookingConverter::convert)
                .toList();
    }

    @Transactional
    public BookingResponse cancel(Long bookingId) {
        User user = currentUserService.getCurrentUser();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> ApiException.notFound("Бронирование не найдено"));

        boolean isOwner = booking.getClient().getId().equals(user.getId());
        boolean isManagerOrAdmin = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.MANAGER || r.getName() == RoleName.ADMIN);
        if (!isOwner && !isManagerOrAdmin) {
            throw ApiException.forbidden("Нет прав на отмену этого бронирования");
        }
        if (booking.getStatus() == BookingStatus.COMPLETED) {
            throw ApiException.conflict("Завершённое бронирование нельзя отменить");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw ApiException.conflict("Бронирование уже отменено");
        }

        Account account = accountRepository.findByUserId(booking.getClient().getId())
                .orElseThrow(() -> ApiException.notFound("Счёт клиента не найден"));
        accountService.refund(account, booking.getTotalAmount(), booking,
                "Возврат за отмену брони #" + booking.getId());

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        return bookingConverter.convert(booking);
    }

    @Transactional
    public BookingResponse completeReturn(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> ApiException.notFound("Бронирование не найдено"));
        if (booking.getStatus() != BookingStatus.ACTIVE && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw ApiException.conflict("Можно завершать только активные/подтверждённые брони");
        }
        booking.setStatus(BookingStatus.COMPLETED);
        booking.setCompletedAt(LocalDateTime.now());
        bookingRepository.save(booking);

        Car car = booking.getCar();
        car.setCurrentStatus(CarStatus.AVAILABLE);
        carRepository.save(car);

        statusIntervalRepository.findOpenInterval(car.getId()).ifPresent(open -> {
            open.setEndDate(LocalDateTime.now());
            statusIntervalRepository.save(open);
        });

        return bookingConverter.convert(booking);
    }
}
