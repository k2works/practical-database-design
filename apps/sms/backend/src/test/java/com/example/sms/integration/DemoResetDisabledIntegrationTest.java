package com.example.sms.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 有効にする指定が無いデモ用の構成では、戻す API が存在しないことのテスト.
 */
@SpringBootTest(properties =
    "spring.datasource.url=jdbc:h2:mem:sms_reset_off;DB_CLOSE_DELAY=-1;MODE=PostgreSQL")
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@DisplayName("戻す API は、指定しなければ使えない")
class DemoResetDisabledIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationContext context;

    @Test
    @DisplayName("デモ用の構成でも、指定が無ければ API が無い")
    void shouldNotExistByDefault() throws Exception {
        mockMvc.perform(post("/api/v1/demo/reset")).andExpect(status().isNotFound());

        assertThat(context.containsBean("demoResetController")).isFalse();
        assertThat(context.containsBean("demoResetService")).isFalse();
    }
}
