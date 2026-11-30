package com.neo.procurement.controller;

import com.neo.procurement.domain.PurchaseOrder;
import com.neo.procurement.repository.PurchaseOrderRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-orders")
public class ProcurementController {

    private final PurchaseOrderRepository purchaseOrderRepository;

    public ProcurementController(PurchaseOrderRepository purchaseOrderRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    @GetMapping
    public List<PurchaseOrder> list() {
        return purchaseOrderRepository.findAll();
    }
}
