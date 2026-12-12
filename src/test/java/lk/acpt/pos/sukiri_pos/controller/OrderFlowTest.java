package lk.acpt.pos.sukiri_pos.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import lk.acpt.pos.sukiri_pos.support.ApiTestSupport;

/** End-to-end order scenarios from spec §11, through the real HTTP API. */
class OrderFlowTest extends ApiTestSupport {

    private static final AtomicInteger SEQ = new AtomicInteger();

    private String admin;
    private String cashier;
    private int chickenKottu;
    private int eggFriedRice;
    private int limeJuice;

    @BeforeEach
    void setUp() throws Exception {
        admin = adminToken();
        cashier = cashierToken();
        call(put("/api/settings"), admin, """
                {"hotelName":"Sukiri Hotel","taxName":"VAT","taxRate":18,"serviceChargeRate":10,
                 "defaultDeliveryFee":250,"billFooter":"Thank you!"}""").andExpect(status().isOk());
        int n = SEQ.incrementAndGet();
        int category = id(call(post("/api/categories"), admin, "{\"name\":\"Flow" + n + "\",\"displayOrder\":1}"));
        chickenKottu = item(category, "CK" + n, "Chicken Kottu " + n, "950", "480");
        eggFriedRice = item(category, "EF" + n, "Egg Fried Rice " + n, "800", "380");
        limeJuice = item(category, "LJ" + n, "Lime Juice " + n, "250", "80");
    }

    @Test
    void dineInTabWithKotsAndCashPayment() throws Exception {
        int table = table();
        String body = json(call(post("/api/orders"), cashier, "{\"orderType\":\"DINE_IN\",\"tableId\":" + table
                + ",\"lines\":[{\"itemId\":" + chickenKottu + ",\"quantity\":2}]}").andExpect(status().isCreated()));
        int orderId = read(body, "$.id");
        int kottuLine = read(body, "$.lines[0].id");
        assertThat((String) read(body, "$.billNo")).matches("SK-\\d{8}-\\d{4}");

        // A second dine-in order on the same table is refused.
        call(post("/api/orders"), cashier, "{\"orderType\":\"DINE_IN\",\"tableId\":" + table + "}")
                .andExpect(status().isConflict());

        call(put("/api/orders/" + orderId + "/lines/" + kottuLine), cashier,
                "{\"quantity\":2,\"discountType\":\"PERCENT\",\"discountValue\":10}").andExpect(status().isOk());
        addLine(orderId, eggFriedRice, 1);

        String kot1 = json(call(post("/api/orders/" + orderId + "/kot"), cashier, null).andExpect(status().isOk()));
        assertThat((List<?>) read(kot1, "$.lines")).hasSize(2);

        addLine(orderId, limeJuice, 2);
        call(post("/api/orders/" + orderId + "/kot"), cashier, null)
                .andExpect(jsonPath("$.kotNumber").value(2))
                .andExpect(jsonPath("$.lines.length()").value(1))
                .andExpect(jsonPath("$.lines[0].quantity").value(2));

        // Nothing left to send
        call(post("/api/orders/" + orderId + "/kot"), cashier, null).andExpect(status().isConflict());

        // Table shows as occupied
        call(get("/api/tables"), cashier, null)
                .andExpect(jsonPath("$[?(@.id == " + table + ")].occupied").value(true));

        call(post("/api/orders/" + orderId + "/payments"), cashier,
                "{\"payments\":[{\"method\":\"CASH\",\"amount\":3906.98,\"tendered\":5000}]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.subtotal").value(3010.00))
                .andExpect(jsonPath("$.serviceCharge").value(301.00))
                .andExpect(jsonPath("$.taxAmount").value(595.98))
                .andExpect(jsonPath("$.grandTotal").value(3906.98))
                .andExpect(jsonPath("$.payments[0].changeGiven").value(1093.02))
                .andExpect(jsonPath("$.balanceDue").value(0));

        // Table is free again; a paid order cannot be edited.
        call(get("/api/tables"), cashier, null)
                .andExpect(jsonPath("$[?(@.id == " + table + ")].occupied").value(false));
        call(post("/api/orders/" + orderId + "/lines"), cashier, "{\"itemId\":" + limeJuice + "}")
                .andExpect(status().isConflict());

        call(get("/api/orders/" + orderId + "/bill"), cashier, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hotelName").value("Sukiri Hotel"))
                .andExpect(jsonPath("$.order.lines.length()").value(3));
    }

    @Test
    void deliveryNeedsCustomerAndAddsFee() throws Exception {
        call(post("/api/orders"), cashier, "{\"orderType\":\"DELIVERY\"}").andExpect(status().isBadRequest());

        String phone = String.format("07%08d", SEQ.incrementAndGet());
        int customer = id(call(post("/api/customers"), cashier,
                "{\"name\":\"Kamal\",\"phone\":\"" + phone + "\",\"address\":\"12 Beach Rd, Galle\"}"));
        call(post("/api/orders"), cashier, "{\"orderType\":\"DELIVERY\",\"customerId\":" + customer
                + ",\"lines\":[{\"itemId\":" + eggFriedRice + "}]}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliveryAddress").value("12 Beach Rd, Galle"))
                .andExpect(jsonPath("$.deliveryFee").value(250.00))
                .andExpect(jsonPath("$.serviceCharge").value(0))
                .andExpect(jsonPath("$.grandTotal").value(1239.00)); // (800 + 250) x 1.18

        // The customer now has orders and cannot be deleted.
        call(delete("/api/customers/" + customer), admin, null).andExpect(status().isConflict());
    }

    @Test
    void discountLimitsAndPriceSnapshots() throws Exception {
        String body = json(call(post("/api/orders"), cashier, "{\"orderType\":\"TAKEAWAY\",\"lines\":[{\"itemId\":"
                + chickenKottu + "}]}"));
        int orderId = read(body, "$.id");
        int lineId = read(body, "$.lines[0].id");

        call(put("/api/orders/" + orderId + "/lines/" + lineId), cashier,
                "{\"quantity\":1,\"discountType\":\"FIXED\",\"discountValue\":950.01}")
                .andExpect(status().isBadRequest());
        call(put("/api/orders/" + orderId + "/lines/" + lineId), cashier,
                "{\"quantity\":1,\"discountType\":\"PERCENT\",\"discountValue\":100}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].lineTotal").value(0));

        // Admin raises the price; the existing line keeps the old price.
        String item = json(call(get("/api/items/" + chickenKottu), admin, null));
        int category = read(item, "$.categoryId");
        call(put("/api/items/" + chickenKottu), admin, "{\"code\":\"" + read(item, "$.code") + "\",\"name\":\""
                + read(item, "$.name") + "\",\"categoryId\":" + category + ",\"sellingPrice\":1100,\"costPrice\":500}")
                .andExpect(status().isOk());
        call(get("/api/orders/" + orderId), cashier, null)
                .andExpect(jsonPath("$.lines[0].unitPrice").value(950.00));
    }

    @Test
    void cancelAndVoidRules() throws Exception {
        // Cashier can cancel before KOT
        int o1 = id(call(post("/api/orders"), cashier, "{\"orderType\":\"TAKEAWAY\",\"lines\":[{\"itemId\":" + limeJuice + "}]}"));
        call(post("/api/orders/" + o1 + "/cancel"), cashier, "{\"reason\":\"Customer left\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));

        // ...but not after KOT; admin can
        int o2 = id(call(post("/api/orders"), cashier, "{\"orderType\":\"TAKEAWAY\",\"lines\":[{\"itemId\":" + limeJuice + "}]}"));
        call(post("/api/orders/" + o2 + "/kot"), cashier, null).andExpect(status().isOk());
        call(post("/api/orders/" + o2 + "/cancel"), cashier, "{\"reason\":\"Changed mind\"}").andExpect(status().isForbidden());
        call(post("/api/orders/" + o2 + "/cancel"), admin, "{\"reason\":\"Changed mind\"}").andExpect(status().isOk());

        // Removing a line already sent to the kitchen needs a reason
        int o3 = id(call(post("/api/orders"), cashier, "{\"orderType\":\"TAKEAWAY\",\"lines\":[{\"itemId\":" + limeJuice
                + "},{\"itemId\":" + eggFriedRice + "}]}"));
        String kot = json(call(post("/api/orders/" + o3 + "/kot"), cashier, null));
        int sentLine = read(kot, "$.order.lines[0].id");
        call(delete("/api/orders/" + o3 + "/lines/" + sentLine), cashier, null).andExpect(status().isBadRequest());
        call(delete("/api/orders/" + o3 + "/lines/" + sentLine).param("reason", "Out of limes"), cashier, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.lines.length()").value(1));

        // Pay o3 with split payment, then void (admin only)
        call(post("/api/orders/" + o3 + "/payments"), cashier,
                "{\"payments\":[{\"method\":\"CARD\",\"amount\":2000}]}").andExpect(status().isBadRequest()); // > balance
        call(post("/api/orders/" + o3 + "/payments"), cashier,
                "{\"payments\":[{\"method\":\"CASH\",\"amount\":500,\"tendered\":500},{\"method\":\"CARD\",\"amount\":444,\"reference\":\"4421\"}]}")
                .andExpect(jsonPath("$.status").value("PAID"));
        call(post("/api/orders/" + o3 + "/void"), cashier, "{\"reason\":\"Wrong entry\"}").andExpect(status().isForbidden());
        call(post("/api/orders/" + o3 + "/void"), admin, "{\"reason\":\"Wrong entry\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VOIDED"));
    }

    // ---------------------------------------------------------------- helpers

    private ResultActions call(MockHttpServletRequestBuilder req, String token, String body) throws Exception {
        req.header("Authorization", bearer(token));
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(req);
    }

    private String json(ResultActions actions) throws Exception {
        return actions.andReturn().getResponse().getContentAsString();
    }

    private int id(ResultActions actions) throws Exception {
        return read(json(actions), "$.id");
    }

    private int item(int category, String code, String name, String price, String cost) throws Exception {
        return id(call(post("/api/items"), admin, "{\"code\":\"" + code + "\",\"name\":\"" + name + "\",\"categoryId\":"
                + category + ",\"sellingPrice\":" + price + ",\"costPrice\":" + cost + "}"));
    }

    private int table() throws Exception {
        return id(call(post("/api/tables"), admin, "{\"name\":\"F" + SEQ.incrementAndGet() + "\"}"));
    }

    private void addLine(int orderId, int itemId, int qty) throws Exception {
        call(post("/api/orders/" + orderId + "/lines"), cashier, "{\"itemId\":" + itemId + ",\"quantity\":" + qty + "}")
                .andExpect(status().isOk());
    }
}
