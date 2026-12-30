package com.bank.mapper;

import com.bank.dto.BeneficiaryDtos;
import com.bank.entity.Beneficiary;

public final class BeneficiaryMapper {

    private BeneficiaryMapper() {
    }

    public static BeneficiaryDtos.BeneficiaryResponse toResponse(Beneficiary beneficiary) {
        return new BeneficiaryDtos.BeneficiaryResponse(
                beneficiary.getId(),
                beneficiary.getName(),
                beneficiary.getAccountNumber(),
                beneficiary.getBankName(),
                beneficiary.getNickname(),
                beneficiary.getCreatedAt()
        );
    }
}
