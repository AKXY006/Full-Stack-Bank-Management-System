package com.bank;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.bank.support.ApiIntegrationTest;

import tools.jackson.databind.JsonNode;

class AccountIntegrationTests extends ApiIntegrationTest {

    @Test
    void openAndListAccounts() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());

        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();

        org.junit.jupiter.api.Assertions.assertTrue(accountNumber > 0);
        org.junit.jupiter.api.Assertions.assertEquals("SAVING", account.get("accountType").asText());
        org.junit.jupiter.api.Assertions.assertEquals("ACTIVE", account.get("status").asText());
        org.junit.jupiter.api.Assertions.assertEquals(0, decimal(account, "balance").compareTo(new BigDecimal("5000.00")));

        mockMvc.perform(get("/account").header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].accountNumber").value(accountNumber));

        mockMvc.perform(get("/account/" + account.get("accountId").asInt())
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountNumber").value(accountNumber))
                .andExpect(jsonPath("$.data.bankName").value("Test Bank"));
    }

    @Test
    void openingDepositBelowMinimumIsRejected() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());

        mockMvc.perform(post("/account/" + bankId)
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("accountType", "SAVING", "initialDeposit", "500.00"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MINIMUM_BALANCE"));
    }

    @Test
    void accountCannotBeOpenedAtInactiveBank() throws Exception {
        String admin = adminToken();
        Integer bankId = createBank(admin);
        Session session = registerUser();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/bank/" + bankId)
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("active", false))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/account/" + bankId)
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("accountType", "SAVING", "initialDeposit", "5000.00"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BANK_INACTIVE"));
    }

    @Test
    void accountsAreScopedToTheirOwner() throws Exception {
        Session owner = registerUser();
        Session stranger = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(owner.token(), bankId, "SAVING", "5000.00");

        mockMvc.perform(get("/account/" + account.get("accountId").asInt())
                        .header("Authorization", bearer(stranger.token())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(get("/account")
                        .header("Authorization", bearer(stranger.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void summaryReflectsBalancesAndTypes() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        openAccount(session.token(), bankId, "SAVING", "5000.00");
        openAccount(session.token(), bankId, "CURRENT", "10000.00");

        mockMvc.perform(get("/account/summary").header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountCount").value(2))
                .andExpect(jsonPath("$.data.activeAccountCount").value(2))
                .andExpect(jsonPath("$.data.accountsByType.SAVING").value(1))
                .andExpect(jsonPath("$.data.accountsByType.CURRENT").value(1))
                .andExpect(jsonPath("$.data.totalBalance").value(15000.00));
    }

    @Test
    void recipientLookupReturnsHolderBankAndBranchDetails() throws Exception {
        Session session = registerUser("Recipient Customer");
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();

        mockMvc.perform(get("/account/lookup")
                        .param("accountNumber", String.valueOf(accountNumber))
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountNumber").value(accountNumber))
                .andExpect(jsonPath("$.data.accountHolderName").value("Recipient Customer"))
                .andExpect(jsonPath("$.data.accountType").value("SAVING"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.bankName").value("Test Bank"))
                .andExpect(jsonPath("$.data.branchName").value(account.get("branchName").asText()))
                .andExpect(jsonPath("$.data.ifscCode").value(account.get("ifscCode").asText()));

        mockMvc.perform(get("/account/lookup")
                        .param("accountNumber", "999999999999")
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void closingAnAccountPaysOutTheRemainingBalance() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");

        mockMvc.perform(delete("/account/" + account.get("accountId").asInt())
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.balance").value(0.00));

        mockMvc.perform(delete("/account/" + account.get("accountId").asInt())
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ACCOUNT_ALREADY_CLOSED"));
    }
}
