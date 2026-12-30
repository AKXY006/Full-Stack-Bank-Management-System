package com.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import com.bank.support.ApiIntegrationTest;

import tools.jackson.databind.JsonNode;

class TransactionIntegrationTests extends ApiIntegrationTest {

    @Test
    void depositAndWithdrawUpdateTheBalance() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();

        mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", accountNumber, "amount", "2500.50"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("DEPOSIT"))
                .andExpect(jsonPath("$.data.direction").value("CREDIT"))
                .andExpect(jsonPath("$.data.balanceAfter").value(7500.50));

        mockMvc.perform(post("/transactions/withdraw")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", accountNumber, "amount", "1000.00"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$.data.direction").value("DEBIT"))
                .andExpect(jsonPath("$.data.balanceAfter").value(6500.50));

        mockMvc.perform(get("/account/" + account.get("accountId").asInt())
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance").value(6500.50));
    }

    @Test
    void legacyPatchRoutesKeepWorking() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();

        mockMvc.perform(patch("/account/deposit/" + accountNumber + "/1500.00")
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance").value(6500.00));

        mockMvc.perform(patch("/account/withdraw/" + accountNumber + "/500.00")
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance").value(6000.00));
    }

    @Test
    void withdrawalCannotBreachMinimumBalance() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "1500.00");

        mockMvc.perform(post("/transactions/withdraw")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "accountNumber", account.get("accountNumber").asLong(),
                                "amount", "1000.00"
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MINIMUM_BALANCE"));
    }

    @Test
    void withdrawalCannotExceedAvailableBalance() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "1200.00");

        mockMvc.perform(post("/transactions/withdraw")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "accountNumber", account.get("accountNumber").asLong(),
                                "amount", "1500.00"
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));
    }

    @Test
    void dailyDebitLimitIsEnforced() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "CURRENT", "300000.00");
        long accountNumber = account.get("accountNumber").asLong();

        mockMvc.perform(post("/transactions/withdraw")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", accountNumber, "amount", "150000.00"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/transactions/withdraw")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", accountNumber, "amount", "60000.00"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DAILY_LIMIT_EXCEEDED"));
    }

    @Test
    void transferMovesMoneyBetweenCustomers() throws Exception {
        Session senderSession = registerUser();
        Session receiverSession = registerUser("Receiver Customer");
        Integer bankId = createBank(adminToken());

        JsonNode senderAccount = openAccount(senderSession.token(), bankId, "SAVING", "10000.00");
        JsonNode receiverAccount = openAccount(receiverSession.token(), bankId, "SAVING", "5000.00");

        mockMvc.perform(post("/transactions/transfer")
                        .header("Authorization", bearer(senderSession.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "senderAccountNumber", senderAccount.get("accountNumber").asLong(),
                                "receiverAccountNumber", receiverAccount.get("accountNumber").asLong(),
                                "amount", "3000.00"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("TRANSFER"))
                .andExpect(jsonPath("$.data.direction").value("DEBIT"))
                .andExpect(jsonPath("$.data.balanceAfter").value(7000.00));

        mockMvc.perform(get("/account")
                        .header("Authorization", bearer(receiverSession.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].balance").value(8000.00));
    }

    @Test
    void customerCannotDebitAnotherCustomersAccount() throws Exception {
        Session owner = registerUser();
        Session stranger = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(owner.token(), bankId, "SAVING", "5000.00");

        mockMvc.perform(post("/transactions/withdraw")
                        .header("Authorization", bearer(stranger.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "accountNumber", account.get("accountNumber").asLong(),
                                "amount", "500.00"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void transferToOwnAccountIsRejected() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();

        mockMvc.perform(post("/transactions/transfer")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "senderAccountNumber", accountNumber,
                                "receiverAccountNumber", accountNumber,
                                "amount", "100.00"
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("SAME_ACCOUNT"));
    }

    @Test
    void idempotencyKeyPreventsDoublePosting() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();

        String body = json(map(
                "accountNumber", accountNumber,
                "amount", "1000.00",
                "idempotencyKey", "deposit-once-1"
        ));

        MvcResult first = mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        MvcResult second = mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals(
                root(first).get("data").get("entryId").asLong(),
                root(second).get("data").get("entryId").asLong()
        );

        mockMvc.perform(get("/account/" + account.get("accountId").asInt())
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance").value(6000.00));
    }

    @Test
    void idempotencyKeyCannotBeReusedForAnotherOperation() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();

        mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "accountNumber", accountNumber,
                                "amount", "1000.00",
                                "idempotencyKey", "reuse-me-1"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/transactions/withdraw")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "accountNumber", accountNumber,
                                "amount", "1000.00",
                                "idempotencyKey", "reuse-me-1"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_CONFLICT"));
    }

    @Test
    void transactionHistoryStatementAndDetailAreAvailable() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");
        long accountNumber = account.get("accountNumber").asLong();
        int accountId = account.get("accountId").asInt();

        MvcResult deposit = mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("accountNumber", accountNumber, "amount", "1000.00"))))
                .andExpect(status().isOk())
                .andReturn();
        String reference = root(deposit).get("data").get("reference").asText();

        mockMvc.perform(get("/transactions").header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        mockMvc.perform(get("/account/" + accountId + "/transactions")
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(2));

        LocalDate today = LocalDate.now();
        mockMvc.perform(get("/account/" + accountId + "/statement")
                        .param("from", today.minusDays(1).toString())
                        .param("to", today.toString())
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(2));

        mockMvc.perform(get("/transactions/" + reference)
                        .header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reference").value(reference))
                .andExpect(jsonPath("$.data.entries.length()").value(1));
    }

    @Test
    void transactionDetailIsScopedToOwner() throws Exception {
        Session owner = registerUser();
        Session stranger = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(owner.token(), bankId, "SAVING", "5000.00");

        MvcResult deposit = mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "accountNumber", account.get("accountNumber").asLong(),
                                "amount", "1000.00"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String reference = root(deposit).get("data").get("reference").asText();

        mockMvc.perform(get("/transactions/" + reference)
                        .header("Authorization", bearer(stranger.token())))
                .andExpect(status().isNotFound());
    }

    @Test
    void amountWithMoreThanTwoDecimalsIsRejected() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");

        mockMvc.perform(post("/transactions/deposit")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "accountNumber", account.get("accountNumber").asLong(),
                                "amount", "10.005"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void transferResponseShowsSenderAndReceiverDetails() throws Exception {
        Session senderSession = registerUser("Sender Customer");
        Session receiverSession = registerUser("Receiver Customer");
        Integer bankId = createBank(adminToken());
        JsonNode senderAccount = openAccount(senderSession.token(), bankId, "SAVING", "10000.00");
        JsonNode receiverAccount = openAccount(receiverSession.token(), bankId, "CURRENT", "5000.00");
        long senderNumber = senderAccount.get("accountNumber").asLong();
        long receiverNumber = receiverAccount.get("accountNumber").asLong();

        MvcResult transfer = mockMvc.perform(post("/transactions/transfer")
                        .header("Authorization", bearer(senderSession.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "senderAccountNumber", senderNumber,
                                "receiverAccountNumber", receiverNumber,
                                "amount", "1500.00"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sender.name").value("Sender Customer"))
                .andExpect(jsonPath("$.data.sender.accountNumber").value(senderNumber))
                .andExpect(jsonPath("$.data.sender.bankName").value("Test Bank"))
                .andExpect(jsonPath("$.data.receiver.name").value("Receiver Customer"))
                .andExpect(jsonPath("$.data.receiver.accountNumber").value(receiverNumber))
                .andExpect(jsonPath("$.data.receiver.bankName").value("Test Bank"))
                .andExpect(jsonPath("$.data.receiver.branchName").value(receiverAccount.get("branchName").asText()))
                .andExpect(jsonPath("$.data.counterpartyName").value("Receiver Customer"))
                .andExpect(jsonPath("$.data.counterpartyBankName").value("Test Bank"))
                .andExpect(jsonPath("$.data.counterpartyBranchName").value(receiverAccount.get("branchName").asText()))
                .andExpect(jsonPath("$.data.accountHolderName").value("Sender Customer"))
                .andExpect(jsonPath("$.data.bankName").value("Test Bank"))
                .andReturn();
        String reference = data(transfer).get("reference").asText();

        MvcResult detail = mockMvc.perform(get("/transactions/" + reference)
                        .header("Authorization", bearer(receiverSession.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sender.name").value("Sender Customer"))
                .andExpect(jsonPath("$.data.receiver.name").value("Receiver Customer"))
                .andReturn();
        JsonNode entries = data(detail).get("entries");
        assertEquals(2, entries.size());
        for (JsonNode entry : entries) {
            assertEquals("Sender Customer", entry.get("sender").get("name").asText());
            assertEquals("Receiver Customer", entry.get("receiver").get("name").asText());
            assertEquals("Test Bank", entry.get("sender").get("bankName").asText());
            assertEquals("Test Bank", entry.get("receiver").get("bankName").asText());
            assertEquals(
                    receiverAccount.get("branchName").asText(),
                    entry.get("receiver").get("branchName").asText()
            );
        }

        mockMvc.perform(get("/account/" + senderAccount.get("accountId").asInt() + "/transactions")
                        .header("Authorization", bearer(senderSession.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].sender.name").value("Sender Customer"))
                .andExpect(jsonPath("$.data.content[0].receiver.name").value("Receiver Customer"));
    }

    @Test
    void transferToUnknownReceiverIsRejected() throws Exception {
        Session session = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode account = openAccount(session.token(), bankId, "SAVING", "5000.00");

        MvcResult result = mockMvc.perform(post("/transactions/transfer")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "senderAccountNumber", account.get("accountNumber").asLong(),
                                "receiverAccountNumber", 999999999998L,
                                "amount", "100.00"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andReturn();
        assertEquals(
                true,
                root(result).get("message").asText().contains("Receiver account number 999999999998")
        );
    }

    @Test
    void transfersCreateBalancedLedgerEntries() throws Exception {
        Session senderSession = registerUser();
        Session receiverSession = registerUser();
        Integer bankId = createBank(adminToken());
        JsonNode senderAccount = openAccount(senderSession.token(), bankId, "SAVING", "10000.00");
        JsonNode receiverAccount = openAccount(receiverSession.token(), bankId, "SAVING", "5000.00");

        MvcResult transfer = mockMvc.perform(post("/transactions/transfer")
                        .header("Authorization", bearer(senderSession.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "senderAccountNumber", senderAccount.get("accountNumber").asLong(),
                                "receiverAccountNumber", receiverAccount.get("accountNumber").asLong(),
                                "amount", "2500.00"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String reference = root(transfer).get("data").get("reference").asText();

        MvcResult detail = mockMvc.perform(get("/transactions/" + reference)
                        .header("Authorization", bearer(receiverSession.token())))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode entries = root(detail).get("data").get("entries");
        assertEquals(2, entries.size());
        BigDecimal debit = BigDecimal.ZERO;
        BigDecimal credit = BigDecimal.ZERO;
        for (JsonNode entry : entries) {
            if ("DEBIT".equals(entry.get("direction").asText())) {
                debit = debit.add(entry.get("amount").decimalValue());
            } else {
                credit = credit.add(entry.get("amount").decimalValue());
            }
        }
        assertEquals(0, debit.compareTo(credit));
        assertNotEquals(0, debit.compareTo(BigDecimal.ZERO));
    }
}
