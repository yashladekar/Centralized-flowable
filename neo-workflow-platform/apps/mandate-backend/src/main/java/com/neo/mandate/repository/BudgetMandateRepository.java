package com.neo.mandate.repository;

import com.neo.mandate.domain.BudgetMandate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BudgetMandateRepository extends JpaRepository<BudgetMandate, Long> {

    Optional<BudgetMandate> findByDepartment(String department);
}
