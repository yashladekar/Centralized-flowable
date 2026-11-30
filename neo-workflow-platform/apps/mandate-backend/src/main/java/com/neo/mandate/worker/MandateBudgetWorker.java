package com.neo.mandate.worker;

import com.neo.contracts.topics.WorkflowTopics;
import com.neo.mandate.domain.BudgetMandate;
import com.neo.mandate.domain.MandateLedger;
import com.neo.mandate.repository.BudgetMandateRepository;
import com.neo.mandate.repository.MandateLedgerRepository;
import org.flowable.external.client.AcquiredExternalWorkerJob;
import org.flowable.external.worker.WorkerResult;
import org.flowable.external.worker.WorkerResultBuilder;
import org.flowable.external.worker.annotation.FlowableWorker;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

@Component
public class MandateBudgetWorker {

    private final BudgetMandateRepository budgetMandateRepository;
    private final MandateLedgerRepository mandateLedgerRepository;
    private final TransactionTemplate transactionTemplate;

    public MandateBudgetWorker(BudgetMandateRepository budgetMandateRepository,
                               MandateLedgerRepository mandateLedgerRepository,
                               PlatformTransactionManager transactionManager) {
        this.budgetMandateRepository = budgetMandateRepository;
        this.mandateLedgerRepository = mandateLedgerRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @FlowableWorker(topic = WorkflowTopics.MANDATE_BUDGET_LOCK)
    public WorkerResult lockBudget(AcquiredExternalWorkerJob job, WorkerResultBuilder resultBuilder) {
        Map<String, Object> variables = job.getVariables();
        String businessKey = asString(variables.get("businessKey"));
        String department = asString(variables.get("department"));
        BigDecimal amount = asDecimal(variables.get("amount"));

        Optional<MandateLedger> existing = mandateLedgerRepository.findByBusinessKey(businessKey);
        if (existing.isPresent()) {
            return resultBuilder.success()
                    .variable("budgetLocked", true)
                    .variable("mandateRef", existing.get().getMandateRef());
        }

        BudgetMandate mandate = budgetMandateRepository.findByDepartment(department)
                .orElseThrow(() -> new IllegalStateException("No budget mandate for department: " + department));
        if (mandate.getAvailableBalance().compareTo(amount) < 0) {
            return resultBuilder.success().variable("budgetLocked", false);
        }

        String mandateRef = "MND-" + businessKey;
        try {
            transactionTemplate.executeWithoutResult(status -> {
                BudgetMandate fresh = budgetMandateRepository.findByDepartment(department)
                        .orElseThrow(() -> new IllegalStateException("No budget mandate for department: " + department));
                if (fresh.getAvailableBalance().compareTo(amount) < 0) {
                    throw new InsufficientFundsException();
                }

                fresh.lock(amount);
                budgetMandateRepository.save(fresh);

                mandateLedgerRepository.save(MandateLedger.builder()
                        .businessKey(businessKey)
                        .amount(amount)
                        .mandateRef(mandateRef)
                        .build());
            });
        } catch (InsufficientFundsException e) {
            return resultBuilder.success().variable("budgetLocked", false);
        } catch (DataIntegrityViolationException e) {
            String existingRef = mandateLedgerRepository.findByBusinessKey(businessKey)
                    .map(MandateLedger::getMandateRef)
                    .orElse(mandateRef);
            return resultBuilder.success()
                    .variable("budgetLocked", true)
                    .variable("mandateRef", existingRef);
        }

        return resultBuilder.success()
                .variable("budgetLocked", true)
                .variable("mandateRef", mandateRef);
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static BigDecimal asDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return new BigDecimal(String.valueOf(value));
    }

    private static final class InsufficientFundsException extends RuntimeException {
    }
}
