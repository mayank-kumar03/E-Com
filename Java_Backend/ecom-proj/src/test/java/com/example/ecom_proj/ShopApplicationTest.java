package com.example.ecom_proj;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.JsonNodeFeature;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Starts the whole application on a real PostgreSQL. Skipped unless TEST_DB_URL, TEST_DB_USERNAME and
 * TEST_DB_PASSWORD point to an empty throwaway database: the tests write to it.
 */
@SpringBootTest(properties = "app.admin-key=test-key")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class ShopApplicationTest {

    private record Reply(int status, MockHttpServletResponse raw, JsonNode body) {

        Reply expect(int expected) {
            assertEquals(expected, status, () -> "Body: " + body);
            return this;
        }

        void expectError(int expected, String code) {
            expect(expected);
            assertEquals(code, text("/code"));
        }

        String text(String pointer) {
            return body.at(pointer).asText();
        }
    }

    private static final String[] ADMIN = {"X-Admin-Key", "test-key"};

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("TEST_DB_URL"));
        registry.add("spring.datasource.username", () -> System.getenv("TEST_DB_USERNAME"));
        registry.add("spring.datasource.password", () -> System.getenv("TEST_DB_PASSWORD"));
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    @Test
    void theOriginalEndpointsStillWork() {
        Reply list = get("/api/products").expect(200);
        assertTrue(list.body().isArray());
        assertTrue(Integer.parseInt(list.raw().getHeader("X-Total-Count")) >= 6);

        Reply iphone = get("/api/product/1").expect(200);
        assertEquals("iPhone 15", iphone.text("/name"));
        assertEquals("999.99", iphone.text("/price"));
        assertEquals("Smartphones", iphone.text("/category"));
        assertEquals("22-09-2023", iphone.text("/releaseDate"));
        assertTrue(iphone.body().at("/productAvailable").asBoolean());
        assertFalse(get("/api/product/6").body().at("/available").asBoolean());
        get("/api/product/999999999").expectError(404, "PRODUCT_NOT_FOUND");
    }

    @Test
    void searchFiltersAndSorts() {
        String word = "Zeta" + UUID.randomUUID().toString().substring(0, 8);
        newVariant(word + " big", "30.00", 1);
        newVariant(word + " small", "10.00", 0);
        Reply found = get("/api/v1/products?sort=PRICE_ASC&q=" + word.toLowerCase()).expect(200);
        assertEquals(2, found.body().at("/totalItems").asInt());
        assertEquals("10.00", found.text("/items/0/variants/0/price"));
        assertEquals(1, get("/api/v1/products?inStock=true&q=" + word).body().at("/totalItems").asInt());
        assertEquals(1, get("/api/v1/products?minPrice=20&q=" + word).body().at("/totalItems").asInt());
        assertEquals(0, get("/api/v1/products?category=laptops&q=" + word).body().at("/totalItems").asInt());
        get("/api/v1/products?size=101").expectError(400, "REQUEST_INVALID");
    }

    @Test
    void fromCartToDelivery() {
        long variant = newVariant("Lamp", "10.00", 5);
        String cart = newCart();
        addItem(cart, variant, 2).expect(200);

        Reply order = placeOrder(cart).expect(201);
        String number = order.text("/orderNumber");
        assertEquals("PLACED", order.text("/status"));
        assertEquals("20.00", order.text("/total"));
        assertEquals("10.00", order.text("/items/0/unitPrice"));
        assertEquals(3, stockOf(variant));
        assertEquals(number, placeOrder(cart).expect(201).text("/orderNumber")); // repeated: same order
        assertEquals(3, stockOf(variant));

        setStatus(number, "DELIVERED").expectError(409, "ORDER_STATE_INVALID");
        setStatus(number, "PACKED").expect(200);
        cancel(number).expectError(409, "ORDER_STATE_INVALID");
        setStatus(number, "SHIPPED").expect(200);
        setStatus(number, "DELIVERED").expect(200);
        assertEquals(4, get("/api/v1/orders/" + number).expect(200).body().at("/history").size());
    }

    @Test
    void cancellingPutsTheStockBack() {
        long variant = newVariant("Lamp", "10.00", 5);
        String cart = newCart();
        addItem(cart, variant, 2).expect(200);
        String number = placeOrder(cart).expect(201).text("/orderNumber");
        assertEquals("CANCELLED", cancel(number).expect(200).text("/status"));
        assertEquals(5, stockOf(variant));
    }

    @Test
    void refusesWhatCannotBeOrdered() {
        long variant = newVariant("Lamp", "10.00", 2);
        String cart = newCart();
        placeOrder(cart).expectError(422, "CART_EMPTY");
        addItem(cart, variant, 3).expectError(409, "INSUFFICIENT_STOCK");
        addItem(cart, variant, 0).expectError(400, "REQUEST_INVALID");
        addItem("unknown", variant, 1).expectError(404, "CART_NOT_FOUND");
        send(HttpMethod.POST, "/api/v1/orders", Map.of("email", "nope"), "X-Cart-Token", cart)
                .expectError(400, "REQUEST_INVALID");
        get("/api/v1/orders/ORD-UNKNOWN").expectError(404, "ORDER_NOT_FOUND");
    }

    @Test
    void theAdminApiNeedsTheKey() {
        get("/api/v1/admin/orders").expectError(401, "ADMIN_KEY_REQUIRED");
        get("/api/v1/admin/orders", "X-Admin-Key", "wrong").expectError(401, "ADMIN_KEY_REQUIRED");
        get("/api/v1/admin/orders", ADMIN).expect(200);
    }

    @Test
    void fiveItemsCannotBeSoldSixTimes() throws Exception {
        long variant = newVariant("Rare", "10.00", 5);
        List<Callable<Reply>> buyers = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String cart = newCart();
            addItem(cart, variant, 1).expect(200);
            buyers.add(() -> placeOrder(cart));
        }
        List<Reply> replies = atOnce(buyers);
        assertEquals(5, replies.stream().filter(reply -> reply.status() == 201).count());
        assertEquals(15, replies.stream().filter(reply -> reply.text("/code").equals("INSUFFICIENT_STOCK")).count());
        assertEquals(0, stockOf(variant));
    }

    @Test
    void aDoubleClickPlacesOneOrder() throws Exception {
        long variant = newVariant("Lamp", "10.00", 5);
        String cart = newCart();
        addItem(cart, variant, 1).expect(200);
        List<Reply> replies = atOnce(Collections.nCopies(8, () -> placeOrder(cart)));
        assertEquals(1, replies.stream().map(reply -> reply.expect(201).text("/orderNumber")).distinct().count());
        assertEquals(4, stockOf(variant));
    }

    private static List<Reply> atOnce(List<Callable<Reply>> calls) throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(calls.size())) {
            List<Reply> replies = new ArrayList<>();
            for (Future<Reply> future : pool.invokeAll(calls)) {
                replies.add(future.get());
            }
            return replies;
        }
    }

    private long newVariant(String name, String price, int stock) {
        return send(HttpMethod.POST, "/api/v1/admin/products", Map.of("name", name, "brand", "Acme", "categoryId", 1,
                "active", true, "variants", List.of(Map.of("sku", UUID.randomUUID().toString(), "name", "Standard",
                        "price", price, "currency", "USD", "initialStock", stock))), ADMIN)
                .expect(201).body().at("/variants/0/id").asLong();
    }

    private int stockOf(long variantId) {
        return send(HttpMethod.POST, "/api/v1/admin/variants/" + variantId + "/stock-adjustments", Map.of("delta", 0),
                ADMIN).expect(200).body().at("/quantity").asInt();
    }

    private String newCart() {
        return send(HttpMethod.POST, "/api/v1/cart", null).expect(201).text("/cartToken");
    }

    private Reply addItem(String cart, long variantId, int quantity) {
        return send(HttpMethod.POST, "/api/v1/cart/items", Map.of("variantId", variantId, "quantity", quantity),
                "X-Cart-Token", cart);
    }

    private Reply placeOrder(String cart) {
        return send(HttpMethod.POST, "/api/v1/orders", Map.of("email", "asha@example.com", "shippingAddress",
                Map.of("name", "Asha Rao", "line1", "1 MG Road", "city", "Pune", "postalCode", "411001",
                        "country", "IN")), "X-Cart-Token", cart);
    }

    private Reply cancel(String orderNumber) {
        return send(HttpMethod.POST, "/api/v1/orders/" + orderNumber + "/cancel", Map.of("reason", "Changed my mind"));
    }

    private Reply setStatus(String orderNumber, String status) {
        return send(HttpMethod.PUT, "/api/v1/admin/orders/" + orderNumber + "/status", Map.of("status", status), ADMIN);
    }

    private Reply get(String path, String... headers) {
        return send(HttpMethod.GET, path, null, headers);
    }

    /** @param headers names and values, alternating */
    private Reply send(HttpMethod method, String path, Object body, String... headers) {
        try {
            MockHttpServletRequestBuilder request = MockMvcRequestBuilders.request(method, path);
            for (int i = 0; i < headers.length; i += 2) {
                request.header(headers[i], headers[i + 1]);
            }
            if (body != null) {
                request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
            }
            MockHttpServletResponse response = mvc.perform(request).andReturn().getResponse();
            return new Reply(response.getStatus(), response, parse(response.getContentAsString(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(method + " " + path + " failed", e);
        }
    }

    /** Keeps 10.00 as it was sent; by default Jackson would turn it into 10.0. */
    private JsonNode parse(String content) throws JsonProcessingException {
        return json.reader().with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                .without(JsonNodeFeature.STRIP_TRAILING_BIGDECIMAL_ZEROES).readTree(content);
    }
}
