package com.neo.claims.controller;

import com.neo.claims.client.CentralFlowableClient;
import com.neo.claims.domain.Claim;
import com.neo.claims.repository.ClaimRepository;
import com.neo.contracts.dto.StartProcessRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimRepository claimRepository;
    private final CentralFlowableClient centralFlowableClient;

    public ClaimController(ClaimRepository claimRepository, CentralFlowableClient centralFlowableClient) {
        this.claimRepository = claimRepository;
        this.centralFlowableClient = centralFlowableClient;
    }

    @GetMapping
    public List<Claim> list() {
        return claimRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<Claim> create(@RequestBody CreateClaimRequest request,
                                        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        Claim claim = Claim.builder()
                .claimCode(request.claimCode())
                .title(request.title())
                .department(request.department())
                .amount(request.amount())
                .status("SUBMITTED")
                .requesterEmail(request.requesterEmail())
                .build();
        claim = claimRepository.save(claim);

        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("claimCode", claim.getClaimCode());
        variables.put("businessKey", claim.getClaimCode());
        variables.put("title", claim.getTitle());
        variables.put("department", claim.getDepartment());
        variables.put("amount", claim.getAmount());
        variables.put("requesterEmail", claim.getRequesterEmail());

        StartProcessRequest startRequest = new StartProcessRequest(
                "crossAppProcurementFlow",
                "claims-app",
                claim.getClaimCode(),
                variables);

        Map<String, Object> response = centralFlowableClient.startProcess(authorization, startRequest);
        claim.setWorkflowInstanceId((String) response.get("processInstanceId"));
        claim = claimRepository.save(claim);

        return ResponseEntity.ok(claim);
    }

    public record CreateClaimRequest(
            String claimCode,
            String title,
            String department,
            BigDecimal amount,
            String requesterEmail) {
    }
}
