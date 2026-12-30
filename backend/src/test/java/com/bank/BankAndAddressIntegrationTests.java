package com.bank;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import com.bank.support.ApiIntegrationTest;

import tools.jackson.databind.JsonNode;

class BankAndAddressIntegrationTests extends ApiIntegrationTest {

    @Test
    void bankCatalogIsPubliclyReadable() throws Exception {
        String admin = adminToken();
        Integer bankId = createBank(admin);
        String ifsc = branchIfsc(bankId, admin);

        mockMvc.perform(get("/bank"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/bank/" + bankId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bankId").value(bankId))
                .andExpect(jsonPath("$.data.ifscCode").value(ifsc));

        mockMvc.perform(get("/bank/ifsc/" + ifsc))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bankId").value(bankId));

        mockMvc.perform(get("/bank/city/Mumbai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/bank/pagination"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));

        mockMvc.perform(get("/bank/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void customerCannotManageBranches() throws Exception {
        Session session = registerUser();

        mockMvc.perform(post("/bank")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(branchPayload("BNKL0999991", uniqueContact()))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/bank")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(branchPayload("BNKL0999992", uniqueContact()))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void branchValidationRejectsBadIfscAndPincode() throws Exception {
        String admin = adminToken();

        mockMvc.perform(post("/bank")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(branchPayload("BADIFSC", uniqueContact()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.ifscCode").exists());

        Map<String, Object> payload = branchPayload(uniqueIfsc(), uniqueContact());
        @SuppressWarnings("unchecked")
        Map<String, Object> address = (Map<String, Object>) payload.get("address");
        address.put("pincode", "12");
        mockMvc.perform(post("/bank")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['address.pincode']").exists());
    }

    @Test
    void duplicateIfscIsRejected() throws Exception {
        String admin = adminToken();
        Integer bankId = createBank(admin);
        String ifsc = branchIfsc(bankId, admin);

        mockMvc.perform(post("/bank")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(branchPayload(ifsc, uniqueContact()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void branchCanBeUpdatedAndDeleted() throws Exception {
        String admin = adminToken();
        Integer bankId = createBank(admin);

        mockMvc.perform(put("/bank/" + bankId)
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map(
                                "bankName", "Renamed Bank",
                                "branchName", "Renamed Branch",
                                "email", "renamed@example.com"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bankName").value("Renamed Bank"))
                .andExpect(jsonPath("$.data.branchName").value("Renamed Branch"));

        mockMvc.perform(delete("/bank/" + bankId).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message").value("Bank branch deleted"));

        mockMvc.perform(get("/bank/" + bankId))
                .andExpect(status().isNotFound());
    }

    @Test
    void branchWithAccountsCannotBeDeleted() throws Exception {
        String admin = adminToken();
        Session session = registerUser();
        Integer bankId = createBank(admin);
        openAccount(session.token(), bankId, "SAVING", "5000.00");

        mockMvc.perform(delete("/bank/" + bankId).header("Authorization", bearer(admin)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BANK_HAS_ACCOUNTS"));
    }

    @Test
    void addressLookupsAndAdminUpdateWork() throws Exception {
        String admin = adminToken();
        Integer bankId = createBank(admin);

        MvcResult bank = mockMvc.perform(get("/bank/" + bankId))
                .andExpect(status().isOk())
                .andReturn();
        int addressId = root(bank).get("data").get("address").get("addressId").asInt();

        mockMvc.perform(get("/address/" + addressId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pincode").value("400001"));

        mockMvc.perform(get("/address/bankid/" + bankId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.city").value("Mumbai"));

        mockMvc.perform(get("/address/city/Mumbai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/address/city/Mumbai/street/1 Test Road"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/address/pincode/400001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(put("/address/" + addressId)
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(addressPayload("2 New Road", "Pune", "411001"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.city").value("Pune"))
                .andExpect(jsonPath("$.data.pincode").value("411001"));

        Session session = registerUser();
        mockMvc.perform(put("/address/" + addressId)
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(addressPayload("3 Other Road", "Delhi", "110001"))))
                .andExpect(status().isForbidden());
    }

    private String branchIfsc(Integer bankId, String admin) throws Exception {
        MvcResult result = mockMvc.perform(get("/bank/" + bankId))
                .andExpect(status().isOk())
                .andReturn();
        String ifsc = root(result).get("data").get("ifscCode").asText();
        assertFalse(ifsc.isBlank());
        return ifsc;
    }

    private Map<String, Object> branchPayload(String ifsc, String contact) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("bankName", "Test Bank");
        payload.put("ifscCode", ifsc);
        payload.put("branchName", "Main Branch");
        payload.put("contactNumber", contact);
        payload.put("email", "branch" + contact + "@example.com");
        payload.put("address", addressPayload("1 Test Road", "Mumbai", "400001"));
        return payload;
    }

    private Map<String, Object> addressPayload(String street, String city, String pincode) {
        Map<String, Object> address = new LinkedHashMap<>();
        address.put("street", street);
        address.put("city", city);
        address.put("state", "Maharashtra");
        address.put("pincode", pincode);
        return address;
    }
}
