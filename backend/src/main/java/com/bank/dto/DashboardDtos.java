package com.bank.dto;

import java.math.BigDecimal;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record DashboardSummaryResponse(
            BigDecimal totalBalance,
            long accountCount,
            long activeAccountCount,
            BigDecimal creditsThisMonth,
            BigDecimal debitsThisMonth,
            List<TransactionDtos.TransactionEntryResponse> recentTransactions
    ) {
    }
}
