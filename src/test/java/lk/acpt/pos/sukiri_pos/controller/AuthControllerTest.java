package lk.acpt.pos.sukiri_pos.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import lk.acpt.pos.sukiri_pos.support.ApiTestSupport;

class AuthControllerTest extends ApiTestSupport {

    @Test
    void loginWithWrongPasswordReturns401WithGenericMessage() throws Exception {
        adminToken(); // make sure the user exists
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"test_admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void loginWithBlankFieldsReturnsFieldErrors() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
    }

    @Test
    void meReturnsCurrentUserWithValidToken() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(cashierToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("test_cashier"))
                .andExpect(jsonPath("$.role").value("CASHIER"));
    }

    @Test
    void protectedEndpointWithoutTokenReturns401Json() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    void invalidTokenReturns401() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cashierCannotAccessReports() throws Exception {
        mvc.perform(get("/api/reports/dashboard").header("Authorization", bearer(cashierToken())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }

    @Test
    void wrongCurrentPasswordReturns400NotLogout() throws Exception {
        mvc.perform(post("/api/auth/change-password").header("Authorization", bearer(cashierToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"nope\",\"newPassword\":\"another1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void corsPreflightFromViteOriginIsAllowed() throws Exception {
        mvc.perform(options("/api/items")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}
