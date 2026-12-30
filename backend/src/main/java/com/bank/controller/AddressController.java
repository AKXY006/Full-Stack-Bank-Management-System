package com.bank.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bank.dto.BankDtos;
import com.bank.service.AddressService;
import com.bank.util.ResponseStructure;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/address")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping("/{addressId}")
    public ResponseEntity<ResponseStructure<BankDtos.AddressResponse>> getById(@PathVariable Integer addressId) {
        return ResponseStructure.ok("Address fetched", addressService.getAddress(addressId));
    }

    @GetMapping("/bankid/{bankId}")
    public ResponseEntity<ResponseStructure<BankDtos.AddressResponse>> getByBankId(@PathVariable Integer bankId) {
        return ResponseStructure.ok("Address fetched", addressService.getBankAddress(bankId));
    }

    @GetMapping("/city/{city}")
    public ResponseEntity<ResponseStructure<List<BankDtos.AddressResponse>>> getByCity(@PathVariable String city) {
        return ResponseStructure.ok("Addresses fetched", addressService.findByCity(city));
    }

    @GetMapping("/city/{city}/street/{street}")
    public ResponseEntity<ResponseStructure<List<BankDtos.AddressResponse>>> getByCityAndStreet(
            @PathVariable String city,
            @PathVariable String street
    ) {
        return ResponseStructure.ok("Addresses fetched", addressService.findByCityAndStreet(city, street));
    }

    @GetMapping("/pincode/{pincode}")
    public ResponseEntity<ResponseStructure<List<BankDtos.AddressResponse>>> getByPincode(
            @PathVariable String pincode
    ) {
        return ResponseStructure.ok("Addresses fetched", addressService.findByPincode(pincode));
    }

    @PutMapping("/{addressId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResponseStructure<BankDtos.AddressResponse>> update(
            @PathVariable Integer addressId,
            @Valid @RequestBody BankDtos.AddressRequest request
    ) {
        return ResponseStructure.ok("Address updated", addressService.updateAddress(addressId, request));
    }
}
