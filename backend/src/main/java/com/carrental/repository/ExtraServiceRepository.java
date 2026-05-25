package com.carrental.repository;

import com.carrental.entity.ExtraService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExtraServiceRepository extends JpaRepository<ExtraService, Long> {
    List<ExtraService> findByActiveTrue();
}
