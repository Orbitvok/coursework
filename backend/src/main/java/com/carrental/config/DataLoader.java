package com.carrental.config;

import com.carrental.entity.*;
import com.carrental.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataLoader implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final BodyTypeRepository bodyTypeRepository;
    private final CarModelRepository carModelRepository;
    private final CarRepository carRepository;
    private final ExtraServiceRepository extraServiceRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        seedRoles();
        seedUsers();
        seedReferenceData();
        seedExtraServices();
        seedCars();
    }

    private void seedRoles() {
        for (RoleName name : RoleName.values()) {
            roleRepository.findByName(name).orElseGet(() ->
                    roleRepository.save(Role.builder().name(name).build()));
        }
    }

    private void seedUsers() {
        Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
        Role managerRole = roleRepository.findByName(RoleName.MANAGER).orElseThrow();
        Role clientRole = roleRepository.findByName(RoleName.CLIENT).orElseThrow();

        createUserIfMissing("admin@test.com", "Анна", "Админова", "+79001234560",
                "admin123", Set.of(adminRole), BigDecimal.ZERO);
        createUserIfMissing("manager@test.com", "Михаил", "Менеджеров", "+79001234561",
                "manager123", Set.of(managerRole), BigDecimal.ZERO);
        createUserIfMissing("client@test.com", "Иван", "Иванов", "+79001234562",
                "client123", Set.of(clientRole), new BigDecimal("100000.00"));
        createUserIfMissing("client2@test.com", "Пётр", "Петров", "+79001234563",
                "client123", Set.of(clientRole), new BigDecimal("5000.00"));
        createUserIfMissing("client3@test.com", "Сергей", "Сидоров", "+79001234564",
                "client123", Set.of(clientRole), new BigDecimal("1000.00"));
    }

    private void createUserIfMissing(String email, String firstName, String lastName, String phone,
                                     String rawPassword, Set<Role> roles, BigDecimal initialBalance) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        User user = User.builder()
                .email(email)
                .firstName(firstName)
                .lastName(lastName)
                .phone(phone)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .enabled(true)
                .roles(new HashSet<>(roles))
                .build();
        user = userRepository.save(user);

        Account account = Account.builder()
                .user(user)
                .balance(initialBalance)
                .build();
        accountRepository.save(account);

        log.info("Создан пользователь: {}", email);
    }

    private void seedReferenceData() {
        ensureManufacturer("Toyota", "Япония");
        ensureManufacturer("BMW", "Германия");
        ensureManufacturer("Hyundai", "Южная Корея");
        ensureManufacturer("Lada", "Россия");
        ensureManufacturer("Kia", "Южная Корея");

        ensureBodyType("Седан");
        ensureBodyType("Внедорожник");
        ensureBodyType("Хэтчбек");
        ensureBodyType("Универсал");
        ensureBodyType("Кроссовер");
    }

    private Manufacturer ensureManufacturer(String name, String country) {
        return manufacturerRepository.findByName(name)
                .orElseGet(() -> manufacturerRepository.save(
                        Manufacturer.builder().name(name).country(country).build()));
    }

    private BodyType ensureBodyType(String name) {
        return bodyTypeRepository.findByName(name)
                .orElseGet(() -> bodyTypeRepository.save(BodyType.builder().name(name).build()));
    }

    private void seedExtraServices() {
        if (extraServiceRepository.count() > 0) {
            return;
        }
        extraServiceRepository.saveAll(List.of(
                ExtraService.builder()
                        .name("Детское кресло")
                        .description("Универсальное детское кресло для возраста 1-7 лет")
                        .pricePerDay(new BigDecimal("300.00"))
                        .active(true).build(),
                ExtraService.builder()
                        .name("GPS-навигатор")
                        .description("Портативный GPS-навигатор с актуальными картами России")
                        .pricePerDay(new BigDecimal("150.00"))
                        .active(true).build(),
                ExtraService.builder()
                        .name("Расширенная страховка")
                        .description("КАСКО без франшизы на период аренды")
                        .pricePerDay(new BigDecimal("500.00"))
                        .active(true).build(),
                ExtraService.builder()
                        .name("Дополнительный водитель")
                        .description("Возможность вписать второго водителя")
                        .pricePerDay(new BigDecimal("200.00"))
                        .active(true).build()
        ));
    }

    private void seedCars() {
        if (carRepository.count() > 0) {
            return;
        }
        Manufacturer toyota = manufacturerRepository.findByName("Toyota").orElseThrow();
        Manufacturer bmw = manufacturerRepository.findByName("BMW").orElseThrow();
        Manufacturer hyundai = manufacturerRepository.findByName("Hyundai").orElseThrow();
        Manufacturer lada = manufacturerRepository.findByName("Lada").orElseThrow();
        Manufacturer kia = manufacturerRepository.findByName("Kia").orElseThrow();

        BodyType sedan = bodyTypeRepository.findByName("Седан").orElseThrow();
        BodyType suv = bodyTypeRepository.findByName("Внедорожник").orElseThrow();
        BodyType hatchback = bodyTypeRepository.findByName("Хэтчбек").orElseThrow();
        BodyType crossover = bodyTypeRepository.findByName("Кроссовер").orElseThrow();

        CarModel camry = carModelRepository.save(CarModel.builder()
                .manufacturer(toyota).bodyType(sedan).name("Camry").seats(5).build());
        CarModel rav4 = carModelRepository.save(CarModel.builder()
                .manufacturer(toyota).bodyType(crossover).name("RAV4").seats(5).build());
        CarModel x5 = carModelRepository.save(CarModel.builder()
                .manufacturer(bmw).bodyType(suv).name("X5").seats(5).build());
        CarModel three = carModelRepository.save(CarModel.builder()
                .manufacturer(bmw).bodyType(sedan).name("3 Series").seats(5).build());
        CarModel solaris = carModelRepository.save(CarModel.builder()
                .manufacturer(hyundai).bodyType(sedan).name("Solaris").seats(5).build());
        CarModel granta = carModelRepository.save(CarModel.builder()
                .manufacturer(lada).bodyType(hatchback).name("Granta").seats(5).build());
        CarModel rio = carModelRepository.save(CarModel.builder()
                .manufacturer(kia).bodyType(sedan).name("Rio").seats(5).build());

        carRepository.saveAll(List.of(
                Car.builder().model(camry).licensePlate("А001АА777").color("Чёрный")
                        .manufactureYear(2023).pricePerDay(new BigDecimal("3500.00"))
                        .mileageKm(15000).photo("toyota_camry.jpg").build(),
                Car.builder().model(rav4).licensePlate("А002АА777").color("Серебристый")
                        .manufactureYear(2022).pricePerDay(new BigDecimal("4200.00"))
                        .mileageKm(28000).photo("toyota_rav4.jpg").build(),
                Car.builder().model(x5).licensePlate("А003АА777").color("Белый")
                        .manufactureYear(2024).pricePerDay(new BigDecimal("8500.00"))
                        .mileageKm(8000).photo("bmw_x5.jpg").build(),
                Car.builder().model(three).licensePlate("А004АА777").color("Синий")
                        .manufactureYear(2023).pricePerDay(new BigDecimal("5500.00"))
                        .mileageKm(20000).photo("bmw_3series.jpg").build(),
                Car.builder().model(solaris).licensePlate("А005АА777").color("Красный")
                        .manufactureYear(2022).pricePerDay(new BigDecimal("1800.00"))
                        .mileageKm(45000).photo("hyundai_solaris.jpg").build(),
                Car.builder().model(granta).licensePlate("А006АА777").color("Белый")
                        .manufactureYear(2023).pricePerDay(new BigDecimal("1200.00"))
                        .mileageKm(35000).photo("lada_granta.jpg").build(),
                Car.builder().model(rio).licensePlate("А007АА777").color("Серый")
                        .manufactureYear(2023).pricePerDay(new BigDecimal("1900.00"))
                        .mileageKm(22000).photo("kia_rio.jpg").build()
        ));
        log.info("Загружены тестовые автомобили (7 шт.)");
    }
}
