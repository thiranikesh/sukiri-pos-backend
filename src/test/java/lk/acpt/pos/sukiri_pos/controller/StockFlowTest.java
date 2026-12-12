package lk.acpt.pos.sukiri_pos.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import lk.acpt.pos.sukiri_pos.support.ApiTestSupport;

/** Ingredient stock rules (spec STK-01..08 and acceptance scenario 8). */
class StockFlowTest extends ApiTestSupport {

    private Integer createIngredient(String token, String name, String opening, String reorder) throws Exception {
        String body = mvc.perform(post("/api/ingredients").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"unit\":\"KG\",\"reorderLevel\":" + reorder
                        + ",\"unitCost\":1400,\"openingQuantity\":" + opening + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return read(body, "$.id");
    }

    private ResultActions move(String token, Integer id, String json) throws Exception {
        return mvc.perform(post("/api/ingredients/" + id + "/movements").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void lowStockAndMovementRules() throws Exception {
        String admin = adminToken();
        Integer chicken = createIngredient(admin, "Test Chicken", "2", "5");

        // Scenario 8: 2.000 KG with reorder level 5.000 is LOW.
        mvc.perform(get("/api/ingredients/" + chicken).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentQuantity").value(2.0))
                .andExpect(jsonPath("$.stockStatus").value("LOW"))
                .andExpect(jsonPath("$.stockValue").value(2800.0));

        // USAGE larger than the stock is rejected (STK-04).
        move(admin, chicken, "{\"type\":\"USAGE\",\"quantity\":3}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("BUSINESS_RULE_VIOLATION"));

        // PURCHASE adds stock and updates the unit cost (STK-05).
        move(admin, chicken, "{\"type\":\"PURCHASE\",\"quantity\":10.5,\"unitCost\":1500}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityChange").value(10.5))
                .andExpect(jsonPath("$.quantityAfter").value(12.5))
                .andExpect(jsonPath("$.ingredient.unitCost").value(1500.0))
                .andExpect(jsonPath("$.ingredient.stockStatus").value("OK"));

        // A purchase needs a unit cost.
        move(admin, chicken, "{\"type\":\"PURCHASE\",\"quantity\":1}").andExpect(status().isBadRequest());

        // WASTAGE removes stock.
        move(admin, chicken, "{\"type\":\"WASTAGE\",\"quantity\":0.25,\"note\":\"Spoiled\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityAfter").value(12.25));

        // ADJUSTMENT sets the counted value and stores the difference; 0 makes it OUT.
        move(admin, chicken, "{\"type\":\"ADJUSTMENT\",\"quantity\":0}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityChange").value(-12.25))
                .andExpect(jsonPath("$.ingredient.stockStatus").value("OUT"));

        // History, newest first: adjustment, wastage, purchase, opening stock.
        mvc.perform(get("/api/ingredients/" + chicken + "/movements").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.content[0].type").value("ADJUSTMENT"))
                .andExpect(jsonPath("$.content[3].note").value("Opening stock"));
        mvc.perform(get("/api/ingredients/" + chicken + "/movements").param("type", "PURCHASE")
                .header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(1));

        // Appears in the low-stock list.
        mvc.perform(get("/api/ingredients").param("lowStock", "true").param("search", "Test Chicken")
                .header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$[0].name").value("Test Chicken"));
    }

    @Test
    void cashierHasReadOnlyAccessWithoutCosts() throws Exception {
        String admin = adminToken();
        Integer id = createIngredient(admin, "Test Leeks", "4", "3");
        String cashier = cashierToken();

        mvc.perform(get("/api/ingredients").param("search", "Test Leeks").header("Authorization", bearer(cashier)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].currentQuantity").value(4.0))
                .andExpect(jsonPath("$[0].unitCost").doesNotExist());
        move(cashier, id, "{\"type\":\"USAGE\",\"quantity\":1}").andExpect(status().isForbidden());
        mvc.perform(get("/api/ingredients/" + id).header("Authorization", bearer(cashier)))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicateNamesAreRejected() throws Exception {
        String admin = adminToken();
        createIngredient(admin, "Test Sugar", "0", "5");
        mvc.perform(post("/api/ingredients").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"test sugar\",\"unit\":\"KG\",\"reorderLevel\":1,\"unitCost\":1}"))
                .andExpect(status().isConflict());
    }
}
