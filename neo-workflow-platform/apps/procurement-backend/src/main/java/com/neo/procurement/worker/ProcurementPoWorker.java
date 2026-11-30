package com.neo.procurement.worker;

import com.neo.contracts.topics.WorkflowTopics;
import com.neo.procurement.domain.PurchaseOrder;
import com.neo.procurement.repository.PurchaseOrderRepository;
import org.flowable.external.client.AcquiredExternalWorkerJob;
import org.flowable.external.worker.WorkerResult;
import org.flowable.external.worker.WorkerResultBuilder;
import org.flowable.external.worker.annotation.FlowableWorker;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

@Component
public class ProcurementPoWorker {

    private static final String VENDOR_NAME = "NEO-VENDOR-01";

    private final PurchaseOrderRepository purchaseOrderRepository;

    public ProcurementPoWorker(PurchaseOrderRepository purchaseOrderRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    @FlowableWorker(topic = WorkflowTopics.PROCUREMENT_CREATE_PO)
    public WorkerResult createPurchaseOrder(AcquiredExternalWorkerJob job, WorkerResultBuilder resultBuilder) {
        Map<String, Object> variables = job.getVariables();
        String claimCode = (String) variables.get("claimCode");
        BigDecimal amount = asDecimal(variables.get("amount"));
        String mandateRef = (String) variables.get("mandateRef");

        Optional<PurchaseOrder> existing = purchaseOrderRepository.findByClaimCode(claimCode);
        if (existing.isPresent()) {
            return resultBuilder.success().variable("poNumber", existing.get().getPoNumber());
        }

        String poNumber = "PO-" + claimCode;
        try {
            purchaseOrderRepository.save(PurchaseOrder.builder()
                    .poNumber(poNumber)
                    .claimCode(claimCode)
                    .mandateRef(mandateRef)
                    .amount(amount)
                    .vendorName(VENDOR_NAME)
                    .status("CREATED")
                    .build());
        } catch (DataIntegrityViolationException e) {
            String existingPoNumber = purchaseOrderRepository.findByClaimCode(claimCode)
                    .map(PurchaseOrder::getPoNumber)
                    .orElse(poNumber);
            return resultBuilder.success().variable("poNumber", existingPoNumber);
        }

        return resultBuilder.success().variable("poNumber", poNumber);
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
}
