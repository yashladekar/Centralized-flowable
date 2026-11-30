package com.neo.mandate;

import com.neo.mandate.domain.BudgetMandate;
import com.neo.mandate.repository.BudgetMandateRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;

@SpringBootApplication
public class MandateBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(MandateBackendApplication.class, args);
    }

    @Bean
    CommandLineRunner seedEngineeringBudget(BudgetMandateRepository repository) {
        return args -> {
            if (repository.findByDepartment("ENGINEERING").isEmpty()) {
                repository.save(BudgetMandate.builder()
                        .department("ENGINEERING")
                        .availableBalance(new BigDecimal("50000.00"))
                        .lockedAmount(BigDecimal.ZERO)
                        .status("ACTIVE")
                        .build());
            }
        };
    }
}
