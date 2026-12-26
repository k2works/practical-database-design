package com.example.sms.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

/**
 * デモ用データを開始の状態に戻す API のテスト（H2）.
 */
@SpringBootTest(properties = {
    "app.demo-reset.enabled=true",
    "spring.datasource.url=jdbc:h2:mem:sms_reset_on;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
})
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@DisplayName("デモ用データを開始の状態に戻す")
class DemoResetIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("API で登録した後に戻すと、番号の採番も含めて起動した直後と同じになる")
    void shouldRestoreInitialState() throws Exception {
        List<String> initial = dump();
        mockMvc.perform(registration()).andExpect(status().isCreated());
        assertThat(dump()).isNotEqualTo(initial);

        mockMvc.perform(post("/api/v1/demo/reset")).andExpect(status().isNoContent());

        assertThat(dump()).isEqualTo(initial);
    }

    @Test
    @DisplayName("戻した後も登録でき、続けて何度でも戻せる")
    void shouldBeRepeatable() throws Exception {
        List<String> initial = dump();
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(registration()).andExpect(status().isCreated());
            mockMvc.perform(post("/api/v1/demo/reset")).andExpect(status().isNoContent());
            assertThat(dump()).isEqualTo(initial);
        }
    }

    private MockHttpServletRequestBuilder registration() {
        return post("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderRequest());
    }

    private String orderRequest() {
        String customerCode = jdbcTemplate.queryForObject(
            "SELECT MIN(\"顧客コード\") FROM \"顧客マスタ\"", String.class);
        String productCode = jdbcTemplate.queryForObject(
            "SELECT MIN(\"商品コード\") FROM \"商品マスタ\"", String.class);
        return "{\"customerCode\":\"" + customerCode + "\",\"customerBranchNumber\":\"00\",\"details\":[{\"productCode\":\""
            + productCode + "\",\"productName\":\"商品\",\"orderQuantity\":1,\"unitPrice\":100}]}";
    }

    /** 全テーブルの定義とデータ。登録した時刻と行の並びは起動のたびに変わるため、比べる対象から外す. */
    private List<String> dump() {
        return jdbcTemplate.queryForList("SCRIPT NOPASSWORDS NOSETTINGS", String.class).stream()
            .flatMap(String::lines)
            .map(line -> line.replaceAll("TIMESTAMP(?: WITH TIME ZONE)? '[^']*'", "TIMESTAMP"))
            .map(line -> line.replaceAll("[,;]$", ""))
            .sorted()
            .toList();
    }
}
