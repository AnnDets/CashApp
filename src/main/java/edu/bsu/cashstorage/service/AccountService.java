package edu.bsu.cashstorage.service;

import edu.bsu.cashstorage.dto.account.AccountInputDTO;
import edu.bsu.cashstorage.entity.Account;
import edu.bsu.cashstorage.mapper.AccountMapper;
import edu.bsu.cashstorage.repository.AccountRepository;
import edu.bsu.cashstorage.repository.OperationRepository;
import edu.bsu.cashstorage.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final OperationRepository operationRepository;
    private final AccountMapper accountMapper;

    @Transactional(readOnly = true)
    public List<Account> getAccountList(UUID userId) {
        return accountRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public Account getAccount(UUID accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));
    }

    @Transactional
    public void deleteAccount(UUID accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        accountRepository.delete(account);

        // remove Outcome Income operations and etc garbage
        operationRepository.removeByAccountIncome_IdIsNullAndAccountOutcome_IdIsNullAndUserId(account.getUser().getId());
    }

    @Transactional
    public Account createAccount(UUID userId, Account entity) {
        userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (Objects.nonNull(entity.getDefaultAccount()) && entity.getDefaultAccount()) {
            removeDefaultMark(userId);
        }
        return accountRepository.save(entity);
    }

    @Transactional
    public Account updateAccount(UUID userId, UUID accountId, Account updated) {
        Account accountToUpdate = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        accountMapper.patchAccount(updated, accountToUpdate);

        if (Objects.nonNull(accountToUpdate.getDefaultAccount()) && accountToUpdate.getDefaultAccount()) {
            removeDefaultMark(userId);
        }
        return accountRepository.save(accountToUpdate);
    }

    protected void removeDefaultMark(UUID userId) {
        accountRepository.setDefaultMark(userId);
    }
}