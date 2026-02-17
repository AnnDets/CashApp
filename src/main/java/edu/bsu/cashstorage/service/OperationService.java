package edu.bsu.cashstorage.service;

import edu.bsu.cashstorage.dto.operation.filter.OperationFilterDTO;
import edu.bsu.cashstorage.entity.Account;
import edu.bsu.cashstorage.entity.Operation;
import edu.bsu.cashstorage.filter.SpecificationService;
import edu.bsu.cashstorage.mapper.OperationMapper;
import edu.bsu.cashstorage.repository.AccountRepository;
import edu.bsu.cashstorage.repository.OperationRepository;
import edu.bsu.cashstorage.validator.OperationValidator;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OperationService {
    private final OperationRepository operationRepository;
    private final AccountRepository accountRepository;
    private final SpecificationService specificationService;
    private final OperationValidator operationValidator;
    private final OperationMapper operationMapper;

    @Transactional(readOnly = true)
    public List<Operation> filterOperations(UUID userId, OperationFilterDTO filter) {
        Specification<Operation> spec = specificationService.createSpecification(userId, filter);
        return operationRepository.findAll(spec);
    }

    @Transactional(readOnly = true)
    public List<Operation> listOperations(UUID userId) {
        return operationRepository.findByUserId(userId);
    }

    @Transactional
    public Operation createOperation(Operation entity) {
        String validationError = operationValidator.validate(entity);
        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }
        populateSystemFields(entity);
        calculateBalanceForInsert(entity);

        return operationRepository.save(entity);
    }

    @Transactional
    public void deleteOperation(UUID operationId) {
        operationRepository.findById(operationId)
                .ifPresent(operation -> {
                    operation.setDeleted(true);
                    operationRepository.save(operation);
                });
    }

    @Transactional
    public Operation updateOperation(UUID operationId, Operation updated) {
        Operation toUpdate = operationRepository.findById(operationId)
                .orElseThrow(() -> new EntityNotFoundException("Operation with id: " + operationId + " not found!"));

        // if nothing special changed => then no validation and recalculation should happen
        if (shouldRecalculate(toUpdate, updated)) {
            String validationError = operationValidator.validate(updated);
            if (validationError != null) {
                throw new IllegalArgumentException(validationError);
            }
            calculateBalanceForUpdate(toUpdate, updated);
        }

        operationMapper.patchEntity(updated, toUpdate);

        return operationRepository.save(toUpdate);
    }

    private boolean shouldRecalculate(Operation oldOp, Operation newOp) {
        return !Objects.equals(oldOp.getIncome(), newOp.getIncome()) ||
                !Objects.equals(oldOp.getOutcome(), newOp.getOutcome()) ||
                !Objects.equals(getAccountId(oldOp.getAccountIncome()), getAccountId(newOp.getAccountIncome())) ||
                !Objects.equals(getAccountId(oldOp.getAccountOutcome()), getAccountId(newOp.getAccountOutcome()));
    }

    private UUID getAccountId(Account account) {
        return account != null ? account.getId() : null;
    }

    private void populateSystemFields(Operation entity) {
        entity.setDeleted(false)
                .setExternalSystemOperationId("not-implemented")
                .setIsProcessed(false);
    }

    private void calculateBalanceForInsert(Operation entity) {
        IncomeOutcome incomeOutcome = getIncomeOutcome(entity);

        if (Objects.nonNull(incomeOutcome.income())) {
            BigDecimal incomeValue = incomeOutcome.income().getCurrentBalance().add(entity.getIncome());
            incomeOutcome.income().setCurrentBalance(incomeValue);
            accountRepository.save(incomeOutcome.income());
        }

        if (Objects.nonNull(incomeOutcome.outcome())) {
            BigDecimal outcomeValue = incomeOutcome.outcome().getCurrentBalance().subtract(entity.getOutcome());
            incomeOutcome.outcome().setCurrentBalance(outcomeValue);
            accountRepository.save(incomeOutcome.outcome());
        }
    }

    private IncomeOutcome getIncomeOutcome(Operation entity) {
        Account income = null, outcome = null;
        if (Objects.nonNull(entity.getAccountIncome())) {
            income = accountRepository.findById(entity.getAccountIncome().getId()).orElse(null);
        }
        if (Objects.nonNull(entity.getAccountOutcome())) {
            outcome = accountRepository.findById(entity.getAccountOutcome().getId()).orElse(null);
        }
        return new IncomeOutcome(income, outcome);
    }

    private void calculateBalanceForUpdate(Operation forUpdate, Operation updated) {
        rollbackBalance(forUpdate);
        calculateBalanceForInsert(updated);
    }

    private void rollbackBalance(Operation forUpdate) {
        IncomeOutcome incomeOutcome = getIncomeOutcome(forUpdate);

        if (Objects.nonNull(incomeOutcome.income())) {
            BigDecimal incomeValue = incomeOutcome.income().getCurrentBalance().subtract(forUpdate.getIncome());
            incomeOutcome.income().setCurrentBalance(incomeValue);
            accountRepository.save(incomeOutcome.income());
        }

        if (Objects.nonNull(incomeOutcome.outcome())) {
            BigDecimal outcomeValue = incomeOutcome.outcome().getCurrentBalance().add(forUpdate.getOutcome());
            incomeOutcome.outcome().setCurrentBalance(outcomeValue);
            accountRepository.save(incomeOutcome.outcome());
        }
    }

    private record IncomeOutcome(Account income, Account outcome) {
    }
}