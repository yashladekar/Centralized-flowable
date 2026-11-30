package com.neo.mandate.controller;

import com.neo.mandate.domain.BudgetMandate;
import com.neo.mandate.domain.MandateLedger;
import com.neo.mandate.repository.BudgetMandateRepository;
import com.neo.mandate.repository.MandateLedgerRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mandates")
public class MandateController {

    private final BudgetMandateRepository budgetMandateRepository;
    private final MandateLedgerRepository mandateLedgerRepository;

    public MandateController(BudgetMandateRepository budgetMandateRepository,
                             MandateLedgerRepository mandateLedgerRepository) {
        this.budgetMandateRepository = budgetMandateRepository;
        this.mandateLedgerRepository = mandateLedgerRepository;
    }

    @GetMapping
    public Map<String, Object> overview() {
        List<BudgetMandate> mandates = budgetMandateRepository.findAll();
        List<MandateLedger> ledgers = mandateLedgerRepository.findAll();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("mandates", mandates);
        response.put("ledgers", ledgers);
        return response;
    }
}
