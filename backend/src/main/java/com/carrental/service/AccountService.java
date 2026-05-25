package com.carrental.service;

import com.carrental.dto.AccountResponse;
import com.carrental.dto.AccountTransactionResponse;
import com.carrental.entity.Account;
import com.carrental.entity.AccountTransaction;
import com.carrental.entity.Booking;
import com.carrental.entity.TransactionType;
import com.carrental.entity.User;
import com.carrental.exception.ApiException;
import com.carrental.repository.AccountRepository;
import com.carrental.repository.AccountTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountTransactionRepository transactionRepository;
    private final CurrentUserService currentUserService;

    @Transactional(readOnly = true)
    public AccountResponse getMyAccount() {
        User user = currentUserService.getCurrentUser();
        Account account = accountRepository.findByUserId(user.getId())
                .orElseThrow(() -> ApiException.notFound("Счёт не найден"));
        return toResponse(account);
    }

    @Transactional
    public AccountResponse deposit(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw ApiException.badRequest("Сумма должна быть положительной");
        }
        User user = currentUserService.getCurrentUser();
        Account account = accountRepository.findByUserId(user.getId())
                .orElseThrow(() -> ApiException.notFound("Счёт не найден"));
        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        AccountTransaction tx = AccountTransaction.builder()
                .account(account)
                .type(TransactionType.DEPOSIT)
                .amount(amount)
                .balanceAfter(account.getBalance())
                .description("Пополнение счёта")
                .build();
        transactionRepository.save(tx);

        return toResponse(account);
    }

    @Transactional
    public AccountTransaction withdraw(Account account, BigDecimal amount, Booking booking, String description) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw ApiException.badRequest("Недостаточно средств на счёте. Баланс: "
                    + account.getBalance() + ", требуется: " + amount);
        }
        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        AccountTransaction tx = AccountTransaction.builder()
                .account(account)
                .type(TransactionType.WITHDRAWAL)
                .amount(amount)
                .balanceAfter(account.getBalance())
                .booking(booking)
                .description(description)
                .build();
        return transactionRepository.save(tx);
    }

    @Transactional
    public AccountTransaction refund(Account account, BigDecimal amount, Booking booking, String description) {
        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        AccountTransaction tx = AccountTransaction.builder()
                .account(account)
                .type(TransactionType.REFUND)
                .amount(amount)
                .balanceAfter(account.getBalance())
                .booking(booking)
                .description(description)
                .build();
        return transactionRepository.save(tx);
    }

    @Transactional(readOnly = true)
    public List<AccountTransactionResponse> getMyTransactions() {
        User user = currentUserService.getCurrentUser();
        Account account = accountRepository.findByUserId(user.getId())
                .orElseThrow(() -> ApiException.notFound("Счёт не найден"));
        return transactionRepository.findByAccountIdOrderByCreatedAtDesc(account.getId()).stream()
                .map(this::toTxResponse)
                .toList();
    }

    private AccountResponse toResponse(Account account) {
        return AccountResponse.builder()
                .id(account.getId())
                .userId(account.getUser().getId())
                .balance(account.getBalance())
                .build();
    }

    private AccountTransactionResponse toTxResponse(AccountTransaction tx) {
        return AccountTransactionResponse.builder()
                .id(tx.getId())
                .type(tx.getType())
                .amount(tx.getAmount())
                .balanceAfter(tx.getBalanceAfter())
                .bookingId(tx.getBooking() != null ? tx.getBooking().getId() : null)
                .description(tx.getDescription())
                .createdAt(tx.getCreatedAt())
                .build();
    }
}
