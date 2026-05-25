package com.carrental.service;

import com.carrental.exception.ApiException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
public class FileStorageService {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final long MAX_BYTES = 5 * 1024 * 1024;
    private static final String PUBLIC_PREFIX = "/uploads/cars/";

    private final Path carsDir;

    public FileStorageService(@Value("${app.upload.cars-dir:./uploads/cars}") String carsDir) {
        this.carsDir = Paths.get(carsDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(carsDir);
        log.info("Каталог для фото авто: {}", carsDir);
    }

    public String saveCarPhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Файл не передан");
        }
        if (file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("Файл больше 5 МБ");
        }
        String original = file.getOriginalFilename();
        String ext = extractExtension(original);
        if (!ALLOWED_EXT.contains(ext)) {
            throw ApiException.badRequest("Недопустимое расширение. Разрешены: " + ALLOWED_EXT);
        }
        String filename = UUID.randomUUID() + "." + ext;
        Path target = carsDir.resolve(filename);
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось сохранить файл", e);
        }
        return filename;
    }

    public void deleteCarPhotoIfLocal(String filename) {
        if (filename == null || filename.isBlank()) {
            return;
        }
        Path file = carsDir.resolve(filename).normalize();
        if (!file.startsWith(carsDir)) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("Не удалось удалить файл {}", file, e);
        }
    }

    public Path getCarsDir() {
        return carsDir;
    }

    private String extractExtension(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) return "";
        return name.substring(dot + 1).toLowerCase();
    }
}
