package com.bank.controller;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bank.dto.BankDtos;
import com.bank.dto.MessageResponse;
import com.bank.dto.PageResponse;
import com.bank.service.BankService;
import com.bank.util.ResponseStructure;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/bank")
@RequiredArgsConstructor
public class BankController {

    private final BankService bankService;

    @GetMapping
    public ResponseEntity<ResponseStructure<List<BankDtos.BankResponse>>> listBanks() {
        return ResponseStructure.ok("Bank branches fetched", bankService.listActiveBanks());
    }

    @GetMapping("/pagination")
    public ResponseEntity<ResponseStructure<PageResponse<BankDtos.BankResponse>>> listBanksPaginated(
            @PageableDefault(size = 10, sort = "bankName", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseStructure.ok("Bank branches fetched", bankService.listActiveBanks(pageable));
    }

    @GetMapping("/ifsc/{ifscCode}")
    public ResponseEntity<ResponseStructure<BankDtos.BankResponse>> getByIfsc(@PathVariable String ifscCode) {
        return ResponseStructure.ok("Bank branch fetched", bankService.getBankByIfsc(ifscCode));
    }

    @GetMapping("/contactnumber/{contactNumber}")
    public ResponseEntity<ResponseStructure<BankDtos.BankResponse>> getByContactNumber(
            @PathVariable String contactNumber
    ) {
        return ResponseStructure.ok("Bank branch fetched", bankService.getBankByContactNumber(contactNumber));
    }

    @GetMapping("/city/{city}")
    public ResponseEntity<ResponseStructure<List<BankDtos.BankResponse>>> getByCity(@PathVariable String city) {
        return ResponseStructure.ok("Bank branches fetched", bankService.getBanksByCity(city));
    }

    @GetMapping("/{bankId}")
    public ResponseEntity<ResponseStructure<BankDtos.BankResponse>> getById(@PathVariable Integer bankId) {
        return ResponseStructure.ok("Bank branch fetched", bankService.getBank(bankId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResponseStructure<BankDtos.BankResponse>> createBank(
            @Valid @RequestBody BankDtos.CreateBankRequest request
    ) {
        return ResponseStructure.created("Bank branch created", bankService.createBank(request));
    }

    @PutMapping("/{bankId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResponseStructure<BankDtos.BankResponse>> updateBank(
            @PathVariable Integer bankId,
            @Valid @RequestBody BankDtos.UpdateBankRequest request
    ) {
        return ResponseStructure.ok("Bank branch updated", bankService.updateBank(bankId, request));
    }

    @DeleteMapping("/{bankId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResponseStructure<MessageResponse>> deleteBank(@PathVariable Integer bankId) {
        bankService.deleteBank(bankId);
        return ResponseStructure.ok("Bank branch deleted", new MessageResponse("Bank branch deleted"));
    }
}
