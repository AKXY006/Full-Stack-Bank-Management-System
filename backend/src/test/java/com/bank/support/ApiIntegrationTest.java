package com.bank.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class ApiIntegrationTest {

    private static final AtomicLong SEQUENCE = new AtomicLong(System.currentTimeMillis() % 1_000_000_000L);

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected Session registerUser() throws Exception {
        String email = uniqueEmail();
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Test Customer",
                                "email", email,
                                "password", "safe-pass-123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return toSession(result, email);
    }

    protected Session registerUser(String fullName) throws Exception {
        String email = uniqueEmail();
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", fullName,
                                "email", email,
                                "password", "safe-pass-123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return toSession(result, email);
    }

    protected String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return root(result).get("token").asText();
    }

    protected String adminToken() throws Exception {
        return login("admin@test.local", "Admin@12345");
    }

    protected Integer createBank(String adminToken) throws Exception {
        String contact = uniqueContact();
        MvcResult result = mockMvc.perform(post("/bank")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "bankName", "Test Bank",
                                "ifscCode", uniqueIfsc(),
                                "branchName", "Test Branch " + contact,
                                "contactNumber", contact,
                                "email", "branch" + contact + "@example.com",
                                "address", Map.of(
                                        "street", "1 Test Road",
                                        "city", "Mumbai",
                                        "state", "Maharashtra",
                                        "pincode", "400001"
                                )
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return data(result).get("bankId").asInt();
    }

    protected JsonNode openAccount(String token, Integer bankId, String accountType, String initialDeposit)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/account/" + bankId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "accountType", accountType,
                                "initialDeposit", initialDeposit
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return data(result);
    }

    protected String json(Map<String, ?> values) {
        return objectMapper.writeValueAsString(values);
    }

    protected Map<String, Object> map(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return map;
    }

    protected JsonNode root(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    protected JsonNode data(MvcResult result) throws Exception {
        return root(result).get("data");
    }

    protected JsonNode content(MvcResult result) throws Exception {
        return data(result).get("content");
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    protected static BigDecimal decimal(JsonNode node, String field) {
        return node.get(field).decimalValue();
    }

    protected static String uniqueEmail() {
        return "customer" + uniqueDigits() + "@example.com";
    }

    protected static String uniqueDigits() {
        long value = SEQUENCE.incrementAndGet();
        return String.format("%09d", Math.floorMod(value, 1_000_000_000L));
    }

    protected static String uniqueContact() {
        return "9" + uniqueDigits();
    }

    protected static String uniqueIfsc() {
        long value = SEQUENCE.incrementAndGet();
        return "TSTA0" + String.format("%06d", Math.floorMod(value, 1_000_000L));
    }

    private Session toSession(MvcResult result, String email) throws Exception {
        JsonNode root = root(result);
        return new Session(
                root.get("token").asText(),
                root.get("refreshToken").asText(),
                root.get("user").get("id").asLong(),
                email
        );
    }

    public record Session(String token, String refreshToken, long userId, String email) {
    }
}
