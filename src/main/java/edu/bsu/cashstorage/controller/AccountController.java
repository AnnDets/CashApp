package edu.bsu.cashstorage.controller;

import edu.bsu.cashstorage.api.APIs;
import edu.bsu.cashstorage.dto.account.AccountDTO;
import edu.bsu.cashstorage.dto.account.AccountInputDTO;
import edu.bsu.cashstorage.dto.account.ListAccountDTO;
import edu.bsu.cashstorage.dto.account.SimpleAccountDTO;
import edu.bsu.cashstorage.entity.Account;
import edu.bsu.cashstorage.entity.User;
import edu.bsu.cashstorage.mapper.AccountMapper;
import edu.bsu.cashstorage.service.AccountService;
import edu.bsu.cashstorage.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(APIs.Server.API_V1_ACCOUNTS)
public class AccountController {
    private final AccountService accountService;
    private final UserService userService;
    private final AccountMapper accountMapper;

    @GetMapping
    public List<ListAccountDTO> getAccountList() {
        User user = userService.getCurrentUser();
        List<Account> accounts = accountService.getAccountList(user.getId());
        return accountMapper.toListDTO(accounts);
    }

    @GetMapping(APIs.Server.ID_PATH)
    public AccountDTO getAccount(@PathVariable(APIs.Params.ID) UUID accountId) {
        Account account = accountService.getAccount(accountId);
        return accountMapper.toDTO(account);
    }

    @DeleteMapping(APIs.Server.ID_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(@PathVariable(APIs.Params.ID) UUID accountId) {
        accountService.deleteAccount(accountId);
    }

    @PatchMapping(APIs.Server.ID_PATH)
    public SimpleAccountDTO updateAccount(@PathVariable(APIs.Params.ID) UUID accountId,
                                          @RequestBody AccountInputDTO accountInputDTO) {
        User user = userService.getCurrentUser();
        Account updated = accountMapper.toEntity(accountInputDTO, user.getId());
        Account updatedAccount = accountService.updateAccount(user.getId(), accountId, updated);
        return accountMapper.toSimpleDTO(updatedAccount);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SimpleAccountDTO createAccount(@RequestBody AccountInputDTO accountInputDTO) {
        User user = userService.getCurrentUser();
        Account account = accountMapper.toEntity(accountInputDTO, user.getId());
        Account createdAccount = accountService.createAccount(user.getId(), account);
        return accountMapper.toSimpleDTO(createdAccount);
    }
}