package com.bank.mapper;

import com.bank.dto.BankDtos;
import com.bank.entity.Address;
import com.bank.entity.Bank;

public final class BankMapper {

    private BankMapper() {
    }

    public static BankDtos.AddressResponse toAddressResponse(Address address) {
        if (address == null) {
            return null;
        }
        return new BankDtos.AddressResponse(
                address.getAddressId(),
                address.getStreet(),
                address.getCity(),
                address.getState(),
                address.getPincode()
        );
    }

    public static BankDtos.BankResponse toResponse(Bank bank) {
        return new BankDtos.BankResponse(
                bank.getBankId(),
                bank.getBankName(),
                bank.getIfscCode(),
                bank.getBranchName(),
                bank.getContactNumber(),
                bank.getEmail(),
                bank.isActive(),
                toAddressResponse(bank.getAddress()),
                bank.getCreatedAt()
        );
    }
}
