package com.neo.claims.worker;

import com.neo.claims.domain.Claim;
import com.neo.claims.repository.ClaimRepository;
import com.neo.contracts.topics.WorkflowTopics;
import org.flowable.external.client.AcquiredExternalWorkerJob;
import org.flowable.external.worker.WorkerResult;
import org.flowable.external.worker.WorkerResultBuilder;
import org.flowable.external.worker.annotation.FlowableWorker;
import org.springframework.stereotype.Component;

@Component
public class ClaimsPayoutWorker {

    private final ClaimRepository claimRepository;

    public ClaimsPayoutWorker(ClaimRepository claimRepository) {
        this.claimRepository = claimRepository;
    }

    @FlowableWorker(topic = WorkflowTopics.CLAIMS_MARK_PAID)
    public WorkerResult markPaid(AcquiredExternalWorkerJob job, WorkerResultBuilder resultBuilder) {
        String claimCode = (String) job.getVariables().get("claimCode");
        String poNumber = (String) job.getVariables().get("poNumber");

        Claim claim = claimRepository.findByClaimCode(claimCode)
                .orElseThrow(() -> new IllegalStateException("Claim not found: " + claimCode));
        claim.setStatus("COMPLETED");
        claim.setPoNumber(poNumber);
        claimRepository.save(claim);

        return resultBuilder.success();
    }
}
