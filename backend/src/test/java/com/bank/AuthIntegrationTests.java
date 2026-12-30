package com.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

class AuthIntegrationTests extends ApiIntegrationTest {

    @Test
    void registrationLoginAndProfileFlow() throws Exception {
        Session session = registerUser();
        assertFalse(session.token().isBlank());
        assertFalse(session.refreshToken().isBlank());

        mockMvc.perform(get("/auth/me").header("Authorization", bearer(session.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(session.email()))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(put("/auth/me")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("fullName", "Updated Customer", "phone", "9876543210"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Customer"))
                .andExpect(jsonPath("$.phone").value("9876543210"));
    }

    @Test
    void loginReturnsFreshAccessToken() throws Exception {
        Session session = registerUser();
        String token = login(session.email(), "safe-pass-123");
        assertFalse(token.isBlank());

        mockMvc.perform(get("/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(session.email()));
    }

    @Test
    void refreshTokenRotationInvalidatesOldToken() throws Exception {
        Session session = registerUser();

        MvcResult refreshed = mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", session.refreshToken()))))
                .andExpect(status().isOk())
                .andReturn();

        String newRefreshToken = root(refreshed).get("refreshToken").asText();
        String newAccessToken = root(refreshed).get("token").asText();
        assertNotEquals(session.refreshToken(), newRefreshToken);

        // Reusing a rotated token is treated as theft and revokes the whole family.
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", session.refreshToken()))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_REUSED"));

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", newRefreshToken))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_REUSED"));

        mockMvc.perform(get("/auth/me").header("Authorization", bearer(newAccessToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", session.email(), "password", "safe-pass-123"))))
                .andExpect(status().isOk());
    }

    @Test
    void weakPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Weak Password",
                                "email", uniqueEmail(),
                                "password", "abcdefgh"
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("WEAK_PASSWORD"));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        Session session = registerUser();
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Duplicate",
                                "email", session.email(),
                                "password", "safe-pass-123"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void invalidCredentialsAreRejected() throws Exception {
        Session session = registerUser();
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", session.email(), "password", "wrong-password-1"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void logoutInvalidatesAccessToken() throws Exception {
        Session session = registerUser();

        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/auth/me").header("Authorization", bearer(session.token())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void passwordChangeInvalidatesExistingTokens() throws Exception {
        Session session = registerUser();

        mockMvc.perform(post("/auth/change-password")
                        .header("Authorization", bearer(session.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "currentPassword", "safe-pass-123",
                                "newPassword", "new-safe-pass-456"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/auth/me").header("Authorization", bearer(session.token())))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", session.email(), "password", "new-safe-pass-456"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", session.email(), "password", "safe-pass-123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void repeatedFailedLoginsLockTheAccount() throws Exception {
        Session session = registerUser();

        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("email", session.email(), "password", "wrong-password-1"))))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", session.email(), "password", "safe-pass-123"))))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
    }

    @Test
    void registeredEmailIsNormalized() throws Exception {
        String email = uniqueEmail();
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Case Test",
                                "email", email.toUpperCase(),
                                "password", "safe-pass-123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        assertEquals(email.toLowerCase(), root(result).get("user").get("email").asText());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", "safe-pass-123"))))
                .andExpect(status().isOk());
    }
}
