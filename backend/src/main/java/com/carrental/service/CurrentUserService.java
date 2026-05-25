package com.carrental.service;

import com.carrental.entity.User;
import com.carrental.exception.ApiException;
import com.carrental.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw ApiException.unauthorized("Не авторизован");
        }
        String email = auth.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> ApiException.unauthorized("Пользователь не найден"));
    }
}
