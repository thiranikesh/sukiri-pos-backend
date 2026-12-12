package lk.acpt.pos.sukiri_pos.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import lk.acpt.pos.sukiri_pos.support.ApiTestSupport;

/**
 * Reports through the HTTP API. The test database is shared with other test classes, so revenue
 * figures are checked as differences and item figures by a unique item.
 */
class ReportApiTest extends ApiTestSupport {

    private String call(MockHttpServletRequestBuilder req, String token, String json) throws Exception {
        req.header("Authorization", bearer(token));
        if (json != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(req).andReturn().getResponse().getContentAsString();
    }

    private Number number(String json, String path) {
        return read(json, path);
    }

    @Test
    void paidOrdersAppearInRevenueItemSalesAndDiscounts() throws Exception {
        String admin = adminToken();
        String cashier = cashierToken();
        int category = read(call(post("/api/categories"), admin, "{\"name\":\"Report Cat\",\"displayOrder\":9}"), "$.id");
        int item = read(call(post("/api/items"), admin, "{\"code\":\"RP-1\",\"name\":\"Report Kottu\",\"categoryId\":"
                + category + ",\"sellingPrice\":1000,\"costPrice\":400}"), "$.id");

        String before = call(get("/api/reports/revenue").param("period", "DAILY"), admin, null);

        // Takeaway: 3 × 1000 with a 10% discount on the line → net 2700, COGS 1200.
        String order = call(post("/api/orders"), cashier, "{\"orderType\":\"TAKEAWAY\",\"lines\":[{\"itemId\":"
                + item + ",\"quantity\":3}]}");
        int orderId = read(order, "$.id");
        int lineId = read(order, "$.lines[0].id");
        order = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .put("/api/orders/" + orderId + "/lines/" + lineId), cashier,
                "{\"quantity\":3,\"discountType\":\"PERCENT\",\"discountValue\":10,\"discountReason\":\"Regular\"}");
        String total = number(order, "$.grandTotal").toString();
        call(post("/api/orders/" + orderId + "/payments"), cashier,
                "{\"payments\":[{\"method\":\"CARD\",\"amount\":" + total + "}]}");

        String after = call(get("/api/reports/revenue").param("period", "DAILY"), admin, null);
        assertThat(number(after, "$.summary.orders").longValue() - number(before, "$.summary.orders").longValue())
                .isEqualTo(1);
        assertThat(number(after, "$.summary.netSales").doubleValue() - number(before, "$.summary.netSales").doubleValue())
                .isEqualTo(2700.0);
        assertThat(number(after, "$.summary.cogs").doubleValue() - number(before, "$.summary.cogs").doubleValue())
                .isEqualTo(1200.0);
        assertThat((List<?>) read(after, "$.breakdown")).hasSize(24);
        assertThat((String) read(after, "$.granularity")).isEqualTo("HOUR");

        String items = call(get("/api/reports/item-sales").param("period", "WEEKLY"), admin, null);
        List<Map<String, Object>> rows = read(items, "$.rows[?(@.code == 'RP-1')]");
        assertThat(rows).hasSize(1);
        Map<String, Object> row = rows.get(0);
        assertThat(((Number) row.get("quantity")).intValue()).isEqualTo(3);
        assertThat(((Number) row.get("grossSales")).doubleValue()).isEqualTo(3000.0);
        assertThat(((Number) row.get("netSales")).doubleValue()).isEqualTo(2700.0);
        assertThat(((Number) row.get("grossProfit")).doubleValue()).isEqualTo(1500.0);
        assertThat(((Number) row.get("marginPercent")).doubleValue()).isEqualTo(55.56);

        String discounts = call(get("/api/reports/discounts").param("period", "MONTHLY"), admin, null);
        List<Map<String, Object>> byItem = read(discounts, "$.byItem[?(@.name == 'Report Kottu')]");
        assertThat(((Number) byItem.get(0).get("amount")).doubleValue()).isEqualTo(300.0);

        mvc.perform(get("/api/reports/item-sales/csv").param("period", "DAILY").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("text/csv")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("item-sales_")));
    }

    @Test
    void lowStockReportSortsOutOfStockFirst() throws Exception {
        String admin = adminToken();
        call(post("/api/ingredients"), admin,
                "{\"name\":\"RPT Low\",\"unit\":\"KG\",\"reorderLevel\":5,\"unitCost\":100,\"openingQuantity\":2}");
        call(post("/api/ingredients"), admin,
                "{\"name\":\"RPT Out\",\"unit\":\"PCS\",\"reorderLevel\":10,\"unitCost\":20}");

        String report = call(get("/api/reports/low-stock"), admin, null);
        List<String> names = read(report, "$.rows[*].name");
        assertThat(names.indexOf("RPT Out")).isLessThan(names.indexOf("RPT Low"));
        List<Map<String, Object>> low = read(report, "$.rows[?(@.name == 'RPT Low')]");
        assertThat(low.get(0).get("status")).isEqualTo("LOW");
        assertThat(((Number) low.get(0).get("shortfall")).doubleValue()).isEqualTo(3.0);
        assertThat(((Number) low.get(0).get("suggestedOrderQuantity")).doubleValue()).isEqualTo(8.0);
        assertThat(((Number) low.get(0).get("estimatedCost")).doubleValue()).isEqualTo(800.0);
    }

    @Test
    void reportsAreAdminOnly() throws Exception {
        String cashier = cashierToken();
        mvc.perform(get("/api/reports/revenue").header("Authorization", bearer(cashier)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reports/dashboard").header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.last7Days.length()").value(7));
        mvc.perform(get("/api/reports/revenue").param("period", "CUSTOM").header("Authorization", bearer(adminToken())))
                .andExpect(status().isBadRequest());
    }
}
