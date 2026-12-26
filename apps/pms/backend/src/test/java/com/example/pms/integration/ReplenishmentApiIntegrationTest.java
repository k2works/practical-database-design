package com.example.pms.integration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 在庫補充（発注・入荷・出庫）API 統合テスト.
 */
@DisplayName("在庫補充 API 統合テスト")
@SuppressWarnings("PMD.UseConcurrentHashMap")
class ReplenishmentApiIntegrationTest extends IntegrationTestBase {

    private static final String ORDERS = "/api/purchase-orders";
    private static final String RECEIVINGS = "/api/receivings";
    private static final String ISSUES = "/api/inventory/issues";
    private static final String ITEM = "TEST-ITEM001";
    private static final String LOCATION = "TEST-LOC001";
    private static final String QUANTITY = "quantity";
    private static final String ORDER_NUMBER = "purchaseOrderNumber";
    private static final String STATUS = "status";

    @BeforeEach
    void setUp() {
        createUnit("個", "個", "個");
        createSupplier("TEST-SUP001", "テスト仕入先");
        createItem(ITEM, "テスト品目1", "材料");
        createLocation(LOCATION, "テスト倉庫");
        cleanup();
    }

    @AfterEach
    void tearDown() {
        cleanup();
    }

    @Nested
    @DisplayName("発注日の指定")
    class OrderDate {

        @Test
        @DisplayName("指定した発注日で登録できる")
        void shouldUseGivenOrderDate() {
            Map<String, Object> request = orderRequest("100", LOCATION);
            request.put("orderDate", "2026-04-01");

            String orderNumber = (String) post(ORDERS, request).getBody().get(ORDER_NUMBER);

            assertThat(get(ORDERS + "/" + orderNumber)).containsEntry("orderDate", "2026-04-01");
        }

        @Test
        @DisplayName("発注日を省略すると当日になる")
        void shouldUseTodayWhenOrderDateIsOmitted() {
            ResponseEntity<Map<String, Object>> response = post(ORDERS, orderRequest("100", LOCATION));

            assertThat(response.getBody()).containsEntry("orderDate", LocalDate.now().toString());
        }
    }

    @Nested
    @DisplayName("入荷の登録")
    class Receive {

        @Test
        @DisplayName("全数を入荷すると在庫が増え、発注が入荷完了になる")
        void shouldIncreaseStockAndCompleteOrder() {
            insertStock("30", "20");
            String orderNumber = createConfirmedOrder("100", LOCATION);
            Map<String, Object> request = receivingRequest(orderNumber, "100");
            request.put("receivingDate", "2026-04-08");

            ResponseEntity<Map<String, Object>> response = post(RECEIVINGS, request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(response.getBody())
                .containsEntry("receivingDate", "2026-04-08")
                .containsEntry("receivingType", "NORMAL")
                .containsEntry("itemCode", ITEM);
            assertStock("130", "120");
            Map<String, Object> order = get(ORDERS + "/" + orderNumber);
            assertThat(order).containsEntry(STATUS, "RECEIVED");
            assertThat(firstDetail(order)).containsEntry("completedFlag", true);
            assertThat(decimal(firstDetail(order).get("receivedQuantity"))).isEqualByComparingTo("100");
            assertThat(get(RECEIVINGS + "/" + response.getBody().get("receivingNumber")))
                .containsEntry(ORDER_NUMBER, orderNumber);
        }

        @Test
        @DisplayName("分けて入荷すると、途中は一部入荷、残りの入荷で入荷完了になる")
        void shouldReceivePartially() {
            String orderNumber = createConfirmedOrder("100", LOCATION);

            assertThat(post(RECEIVINGS, receivingRequest(orderNumber, "40")).getBody())
                .containsEntry("receivingType", "SPLIT");
            assertThat(get(ORDERS + "/" + orderNumber)).containsEntry(STATUS, "PARTIALLY_RECEIVED");
            assertStock("40", "40");

            post(RECEIVINGS, receivingRequest(orderNumber, "60"));
            assertThat(get(ORDERS + "/" + orderNumber)).containsEntry(STATUS, "RECEIVED");
            assertStock("100", "100");
        }

        @Test
        @DisplayName("明細が残っていれば、1 行を入荷し終えても一部入荷のままになる")
        void shouldStayPartiallyReceivedWhileOtherLinesRemain() {
            Map<String, Object> request = orderRequest("10", LOCATION);
            request.put("details", List.of(detail("10", LOCATION), detail("20", LOCATION)));
            String orderNumber = confirm(request);

            post(RECEIVINGS, receivingRequest(orderNumber, "10"));

            assertThat(get(ORDERS + "/" + orderNumber)).containsEntry(STATUS, "PARTIALLY_RECEIVED");
        }

        @Test
        @DisplayName("発注残を超える入荷は拒否し、在庫も発注も変えない")
        void shouldRejectExcessReceiving() {
            String orderNumber = createConfirmedOrder("100", LOCATION);
            post(RECEIVINGS, receivingRequest(orderNumber, "70"));

            assertThat(post(RECEIVINGS, receivingRequest(orderNumber, "31")).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);

            assertStock("70", "70");
            assertThat(decimal(firstDetail(get(ORDERS + "/" + orderNumber)).get("receivedQuantity")))
                .isEqualByComparingTo("70");
        }

        @Test
        @DisplayName("確定していない発注の入荷は拒否する")
        void shouldRejectUnconfirmedOrder() {
            String orderNumber = (String) post(ORDERS, orderRequest("100", LOCATION)).getBody().get(ORDER_NUMBER);

            assertThat(post(RECEIVINGS, receivingRequest(orderNumber, "100")).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        }

        @Test
        @DisplayName("納入場所の無い発注の入荷は拒否する")
        void shouldRejectOrderWithoutDeliveryLocation() {
            String orderNumber = createConfirmedOrder("100", null);

            assertThat(post(RECEIVINGS, receivingRequest(orderNumber, "100")).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        }

        @Test
        @DisplayName("発注・発注行・入荷が無ければ 404、数量が 0 なら 400 を返す")
        void shouldRejectInvalidRequests() {
            String orderNumber = createConfirmedOrder("100", LOCATION);
            Map<String, Object> unknownLine = receivingRequest(orderNumber, "1");
            unknownLine.put("lineNumber", 9);

            assertThat(post(RECEIVINGS, receivingRequest("NOT-EXIST", "1")).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(post(RECEIVINGS, unknownLine).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(exchangeGet(RECEIVINGS + "/NOT-EXIST").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(post(RECEIVINGS, receivingRequest(orderNumber, "0")).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }

    @Nested
    @DisplayName("出庫の登録")
    class IssueStock {

        @Test
        @DisplayName("出庫すると在庫が減り、記録が残る")
        void shouldDecreaseStock() {
            insertStock("100", "80");
            Map<String, Object> request = issueRequest("30");
            request.put("issueDate", "2026-04-02");

            ResponseEntity<Map<String, Object>> response = post(ISSUES, request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(response.getBody()).containsEntry("issueDate", "2026-04-02");
            assertThat(decimal(response.getBody().get(QUANTITY))).isEqualByComparingTo("30");
            assertStock("70", "50");
            assertThat(jdbcTemplate.queryForObject(
                "SELECT \"調整数\" FROM \"在庫調整データ\" WHERE \"在庫調整番号\" = ?",
                BigDecimal.class, response.getBody().get("issueNumber"))).isEqualByComparingTo("-30");
        }

        @Test
        @DisplayName("合格数を超える出庫は拒否し、在庫を変えない")
        void shouldRejectInsufficientStock() {
            insertStock("100", "80");

            assertThat(post(ISSUES, issueRequest("81")).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);

            assertStock("100", "80");
        }

        @Test
        @DisplayName("在庫の行が無ければ在庫不足、数量が負なら 400 を返す")
        void shouldRejectInvalidRequests() {
            assertThat(post(ISSUES, issueRequest("1")).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
            assertThat(post(ISSUES, issueRequest("-1")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }

    private String createConfirmedOrder(String quantity, String location) {
        return confirm(orderRequest(quantity, location));
    }

    private String confirm(Map<String, Object> request) {
        String orderNumber = (String) post(ORDERS, request).getBody().get(ORDER_NUMBER);
        post(ORDERS + "/" + orderNumber + "/confirm", Map.of());
        return orderNumber;
    }

    private Map<String, Object> orderRequest(String quantity, String location) {
        Map<String, Object> request = new HashMap<>();
        request.put("supplierCode", "TEST-SUP001");
        request.put("details", List.of(detail(quantity, location)));
        return request;
    }

    private Map<String, Object> detail(String quantity, String location) {
        Map<String, Object> detail = new HashMap<>();
        detail.put("itemCode", ITEM);
        detail.put("orderQuantity", new BigDecimal(quantity));
        detail.put("expectedReceivingDate", "2026-04-08");
        detail.put("deliveryLocationCode", location);
        return detail;
    }

    private Map<String, Object> receivingRequest(String orderNumber, String quantity) {
        Map<String, Object> request = new HashMap<>();
        request.put(ORDER_NUMBER, orderNumber);
        request.put("lineNumber", 1);
        request.put(QUANTITY, new BigDecimal(quantity));
        return request;
    }

    private Map<String, Object> issueRequest(String quantity) {
        Map<String, Object> request = new HashMap<>();
        request.put("itemCode", ITEM);
        request.put("locationCode", LOCATION);
        request.put(QUANTITY, new BigDecimal(quantity));
        return request;
    }

    private ResponseEntity<Map<String, Object>> post(String path, Map<String, Object> body) {
        return getRestClient().post().uri(path).body(body).retrieve()
            .onStatus(HttpStatusCode::isError, (req, res) -> { })
            .toEntity(new ParameterizedTypeReference<>() { });
    }

    private ResponseEntity<Map<String, Object>> exchangeGet(String path) {
        return getRestClient().get().uri(path).retrieve()
            .onStatus(HttpStatusCode::isError, (req, res) -> { })
            .toEntity(new ParameterizedTypeReference<>() { });
    }

    private Map<String, Object> get(String path) {
        return exchangeGet(path).getBody();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> firstDetail(Map<String, Object> order) {
        return ((List<Map<String, Object>>) order.get("details")).getFirst();
    }

    private BigDecimal decimal(Object value) {
        return new BigDecimal(value.toString());
    }

    private void insertStock(String stock, String passed) {
        jdbcTemplate.update(
            "INSERT INTO \"在庫情報\" (\"場所コード\", \"品目コード\", \"在庫数量\", \"合格数\", \"不良数\", \"未検査数\") "
                + "VALUES (?, ?, ?, ?, 0, ?)",
            LOCATION, ITEM, new BigDecimal(stock), new BigDecimal(passed),
            new BigDecimal(stock).subtract(new BigDecimal(passed)));
    }

    private void assertStock(String stock, String passed) {
        Map<String, Object> row = jdbcTemplate.queryForMap(
            "SELECT \"在庫数量\", \"合格数\" FROM \"在庫情報\" WHERE \"場所コード\" = ? AND \"品目コード\" = ?",
            LOCATION, ITEM);
        assertThat(decimal(row.get("在庫数量"))).isEqualByComparingTo(stock);
        assertThat(decimal(row.get("合格数"))).isEqualByComparingTo(passed);
    }

    private void cleanup() {
        jdbcTemplate.execute("DELETE FROM \"入荷受入データ\" WHERE \"品目コード\" LIKE 'TEST%'");
        jdbcTemplate.execute("DELETE FROM \"在庫調整データ\" WHERE \"品目コード\" LIKE 'TEST%'");
        jdbcTemplate.execute("DELETE FROM \"在庫情報\" WHERE \"品目コード\" LIKE 'TEST%'");
        cleanupPurchaseOrderData();
    }
}
