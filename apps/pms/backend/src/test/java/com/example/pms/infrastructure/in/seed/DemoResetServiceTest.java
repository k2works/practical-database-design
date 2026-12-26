package com.example.pms.infrastructure.in.seed;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * DemoResetService の接続先の検査のテスト.
 */
@DisplayName("デモ用データを戻すサービス")
class DemoResetServiceTest {

    @Test
    @DisplayName("メモリ上の H2 以外につながっているときは、作れない")
    void shouldRejectOtherDatabase() {
        assertThatThrownBy(() ->
            new DemoResetService(null, null, "jdbc:postgresql://localhost:5432/pms", null, null))
            .isInstanceOf(IllegalStateException.class);
    }
}
