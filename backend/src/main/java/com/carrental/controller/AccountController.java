package com.carrental.controller;

import com.carrental.dto.AccountResponse;
import com.carrental.dto.AccountTransactionResponse;
import com.carrental.dto.DepositRequest;
import com.carrental.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/account")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping("/me")
    public AccountResponse myAccount() {
        return accountService.getMyAccount();
    }

    @PostMapping("/deposit")
    public AccountResponse deposit(@Valid @RequestBody DepositRequest request) {
        return accountService.deposit(request.getAmount());
    }

    @GetMapping("/transactions")
    public List<AccountTransactionResponse> myTransactions() {
        return accountService.getMyTransactions();
    }
}
