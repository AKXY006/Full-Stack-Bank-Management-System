package com.bank.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bank.dto.BeneficiaryDtos;
import com.bank.dto.MessageResponse;
import com.bank.security.UserPrincipal;
import com.bank.service.BeneficiaryService;
import com.bank.util.ResponseStructure;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/beneficiaries")
@RequiredArgsConstructor
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    @GetMapping
    public ResponseEntity<ResponseStructure<List<BeneficiaryDtos.BeneficiaryResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseStructure.ok("Beneficiaries fetched", beneficiaryService.list(principal));
    }

    @PostMapping
    public ResponseEntity<ResponseStructure<BeneficiaryDtos.BeneficiaryResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody BeneficiaryDtos.CreateBeneficiaryRequest request
    ) {
        return ResponseStructure.created("Beneficiary added", beneficiaryService.create(principal, request));
    }

    @PutMapping("/{beneficiaryId}")
    public ResponseEntity<ResponseStructure<BeneficiaryDtos.BeneficiaryResponse>> update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long beneficiaryId,
            @Valid @RequestBody BeneficiaryDtos.UpdateBeneficiaryRequest request
    ) {
        return ResponseStructure.ok(
                "Beneficiary updated",
                beneficiaryService.update(principal, beneficiaryId, request)
        );
    }

    @DeleteMapping("/{beneficiaryId}")
    public ResponseEntity<ResponseStructure<MessageResponse>> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long beneficiaryId
    ) {
        beneficiaryService.delete(principal, beneficiaryId);
        return ResponseStructure.ok("Beneficiary removed", new MessageResponse("Beneficiary removed"));
    }
}
