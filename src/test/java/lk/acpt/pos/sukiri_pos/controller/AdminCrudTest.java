package lk.acpt.pos.sukiri_pos.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import lk.acpt.pos.sukiri_pos.support.ApiTestSupport;

class AdminCrudTest extends ApiTestSupport {

    private Integer createCategory(String token, String name) throws Exception {
        String body = mvc.perform(post("/api/categories").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"displayOrder\":1}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return read(body, "$.id");
    }

    @Test
    void itemCrudHidesCostFromCashierAndRejectsDuplicates() throws Exception {
        String admin = adminToken();
        Integer categoryId = createCategory(admin, "Test Kottu");
        String item = "{\"code\":\"tk-1\",\"name\":\"Test Kottu One\",\"categoryId\":" + categoryId
                + ",\"sellingPrice\":950,\"costPrice\":480}";

        mvc.perform(post("/api/items").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content(item))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("TK-1"))
                .andExpect(jsonPath("$.marginPercent").value(49.47));

        mvc.perform(post("/api/items").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content(item))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/items").param("categoryId", categoryId.toString())
                .header("Authorization", bearer(cashierToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Test Kottu One"))
                .andExpect(jsonPath("$[0].costPrice").doesNotExist())
                .andExpect(jsonPath("$[0].marginPercent").doesNotExist());
    }

    @Test
    void itemValidationRejectsZeroPrice() throws Exception {
        mvc.perform(post("/api/items").header("Authorization", bearer(adminToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"X1\",\"name\":\"X\",\"categoryId\":1,\"sellingPrice\":0,\"costPrice\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("sellingPrice")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("costPrice")));
    }

    @Test
    void cashierCannotCreateItemsOrChangeSettings() throws Exception {
        String cashier = cashierToken();
        mvc.perform(post("/api/categories").header("Authorization", bearer(cashier))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nope\",\"displayOrder\":1}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/settings").header("Authorization", bearer(cashier)))
                .andExpect(status().isOk());
        mvc.perform(put("/api/settings").header("Authorization", bearer(cashier))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerPhoneMustBeValidAndUnique() throws Exception {
        String cashier = cashierToken();
        mvc.perform(post("/api/customers").header("Authorization", bearer(cashier))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Kamal\",\"phone\":\"77123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("phone"));

        String ok = "{\"name\":\"Kamal\",\"phone\":\"0779998887\",\"address\":\"Galle\"}";
        mvc.perform(post("/api/customers").header("Authorization", bearer(cashier))
                .contentType(MediaType.APPLICATION_JSON).content(ok))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/customers").header("Authorization", bearer(cashier))
                .contentType(MediaType.APPLICATION_JSON).content(ok))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/customers").param("search", "999888").header("Authorization", bearer(cashier)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Kamal"));
    }

    @Test
    void adminCannotDeactivateThemselves() throws Exception {
        String admin = adminToken();
        Long adminId = userRepository.findByUsername("test_admin").orElseThrow().getId();
        mvc.perform(put("/api/users/" + adminId).header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Me\",\"role\":\"ADMIN\",\"active\":false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("BUSINESS_RULE_VIOLATION"));
    }

    @Test
    void newUserMustChangePassword() throws Exception {
        mvc.perform(post("/api/users").header("Authorization", bearer(adminToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"Nimal\",\"fullName\":\"Nimal Perera\",\"role\":\"CASHIER\",\"password\":\"start123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("nimal"))
                .andExpect(jsonPath("$.mustChangePassword").value(true));
    }
}
