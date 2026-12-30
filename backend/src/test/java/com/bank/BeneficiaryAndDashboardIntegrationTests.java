package com.bank;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import com.bank.support.ApiIntegrationTest;

import tools.jackson.databind.JsonNode;

class BeneficiaryAndDashboardIntegrationTests extends ApiIntegrationTest {

    @Test
    void beneficiaryLifecycle() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();

        MvcResult created = mockMvc.perform(post("/beneficiaries")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "name", "Ravi Kumar",
                                "accountNumber", accountNumber,
                                "bankName", "Test Bank",
                                "nickname", "Ravi"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Ravi Kumar"))
                .andExpect(jsonPath("$.data.nickname").value("Ravi"))
                .andReturn();
        long beneficiaryId = root(created).get("data").get("id").asLong();

        mockMvc.perform(post("/beneficiaries")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("name", "Duplicate", "accountNumber", accountNumber))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));

        mockMvc.perform(get("/beneficiaries").header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(put("/beneficiaries/" + beneficiaryId)
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("name", "Ravi K", "bankName", "Test Bank", "nickname", "RK"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Ravi K"))
                .andExpect(jsonPath("$.data.nickname").value("RK"));

        mockMvc.perform(delete("/beneficiaries/" + beneficiaryId)
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/beneficiaries").header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void beneficiaryMustReferenceAnExistingAccount() throws Exception {
        Session session = registerUser();

        mockMvc.perform(post("/beneficiaries")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("name", "Ghost", "accountNumber", 999999999999L))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void beneficiariesAreScopedToTheirOwner() throws Exception {
        Session owner = registerUser();
        Session stranger = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(owner.token(), bankId, "SAVING", "5000.00");

        MvcResult created = mockMvc.perform(post("/beneficiaries")
                        .header("Authorization", bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "name", "Own Contact",
                                "accountNumber", account.get("accountNumber").asLong()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long beneficiaryId = root(created).get("data").get("id").asLong();

        mockMvc.perform(get("/beneficiaries").header("Authorization", bearer(stranger.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(delete("/beneficiaries/" + beneficiaryId)
                        .header("Authorization", bearer(stranger.token())))
                .andExpect(status().isNotFound());
    }

    @Test
    void dashboardSummarisesAccountsAndActivity() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();

        mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", accountNumber, "amount", "1000.00"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/transactions/withdraw")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", accountNumber, "amount", "500.00"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/dashboard").header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalBalance").value(5500.00))
                .andExpect(jsonPath("$.data.accountCount").value(1))
                .andExpect(jsonPath("$.data.activeAccountCount").value(1))
                .andExpect(jsonPath("$.data.creditsThisMonth").value(6000.00))
                .andExpect(jsonPath("$.data.debitsThisMonth").value(500.00))
                .andExpect(jsonPath("$.data.recentTransactions.length()").value(3));
    }

    @Test
    void dashboardRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }
}
