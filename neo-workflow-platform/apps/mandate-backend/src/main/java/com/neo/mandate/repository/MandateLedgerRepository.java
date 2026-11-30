package com.neo.mandate.repository;

import com.neo.mandate.domain.MandateLedger;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MandateLedgerRepository extends JpaRepository<MandateLedger, Long> {

    Optional<MandateLedger> findByBusinessKey(String businessKey);
}
