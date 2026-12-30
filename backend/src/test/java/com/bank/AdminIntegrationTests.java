package com.bank;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import com.bank.support.ApiIntegrationTest;

import tools.jackson.databind.JsonNode;

class AdminIntegrationTests extends ApiIntegrationTest {

    @Test
    void customerCannotAccessAdminApi() throws Exception {
        Session session = registerUser();

        mockMvc.perform(get("/admin/dashboard").header("Authorization", bearer(session.token())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void adminDashboardAggregatesBankWideNumbers() throws Exception {
        String admin = adminToken();
        Session session = registerUser();
        Integer bankId = createBank(admin);
        openAccount(session.token(), bankId, "SAVING", "5000.00");

        mockMvc.perform(get("/admin/dashboard").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCustomers").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.totalAccounts").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.totalDeposits").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5000.00)))
                .andExpect(jsonPath("$.data.transactionsToday").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void adminCanSearchAndInspectCustomers() throws Exception {
        String admin = adminToken();
        Session session = registerUser("Searchable Customer");

        mockMvc.perform(get("/admin/customers")
                        .param("query", "Searchable")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].email").value(session.email()))
                .andExpect(jsonPath("$.data.content[0].role").value("CUSTOMER"));

        mockMvc.perform(get("/admin/customers/" + session.userId())
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(session.userId()))
                .andExpect(jsonPath("$.data.fullName").value("Searchable Customer"));
    }

    @Test
    void suspendingCustomerBlocksLoginAndRevokesTokens() throws Exception {
        String admin = adminToken();
        Session session = registerUser();

        mockMvc.perform(patch("/admin/customers/" + session.userId() + "/status")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "SUSPENDED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUSPENDED"));

        mockMvc.perform(get("/auth/me").header("Authorization", bearer(session.token())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", session.email(), "password", "safe-pass-123"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(patch("/admin/customers/" + session.userId() + "/status")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "ACTIVE"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", session.email(), "password", "safe-pass-123"))))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanPromoteCustomerAndNewAdminCanUseAdminApi() throws Exception {
        String admin = adminToken();
        Session session = registerUser();

        mockMvc.perform(patch("/admin/customers/" + session.userId() + "/role")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ADMIN"));

        String promotedToken = login(session.email(), "safe-pass-123");
        mockMvc.perform(get("/admin/dashboard").header("Authorization", bearer(promotedToken)))
                .andExpect(status().isOk());
    }

    @Test
    void adminCannotDemoteThemselves() throws Exception {
        String admin = adminToken();

        MvcResult me = mockMvc.perform(get("/auth/me").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andReturn();
        long adminId = root(me).get("id").asLong();

        mockMvc.perform(patch("/admin/customers/" + adminId + "/role")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("role", "CUSTOMER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void adminCanListAccountsAndFilterThem() throws Exception {
        String admin = adminToken();
        Session session = registerUser();
        Integer bankId = createBank(admin);
        openAccount(session.token(), bankId, "SAVING", "5000.00");
        openAccount(session.token(), bankId, "CURRENT", "10000.00");

        mockMvc.perform(get("/admin/accounts")
                        .param("accountType", "SAVING")
                        .param("status", "ACTIVE")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].accountType").value("SAVING"));

        mockMvc.perform(get("/admin/accounts").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(2));
    }

    @Test
    void adminCanPostDepositsAndFreezeAccounts() throws Exception {
        String admin = adminToken();
        Session session = registerUser();
        Integer bankId = createBank(admin);
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();
        int accountId = account.get("accountId").asInt();

        mockMvc.perform(post("/admin/accounts/deposit")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", accountNumber, "amount", "1500.00"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceAfter").value(6500.00));

        mockMvc.perform(get("/account").header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].balance").value(6500.00));

        mockMvc.perform(patch("/admin/accounts/" + accountId + "/status")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "FROZEN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FROZEN"));

        mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", accountNumber, "amount", "100.00"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_ACTIVE"));
    }

    @Test
    void adminCanListAllTransactions() throws Exception {
        String admin = adminToken();
        Session session = registerUser();
        Integer bankId = createBank(admin);
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");

        mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", account.get("accountNumber").asLong(), "amount", "100.00"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/transactions").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.data.content[0].entries").isArray());
    }
}
