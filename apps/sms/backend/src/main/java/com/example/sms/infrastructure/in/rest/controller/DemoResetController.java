package com.example.sms.infrastructure.in.rest.controller;

import com.example.sms.infrastructure.in.seed.DemoResetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * デモ用データのリセット API Controller.
 * demo プロファイルで、app.demo-reset.enabled=true を指定したときだけ使える.
 */
@RestController
@RequestMapping("/api/v1/demo/reset")
@Profile("demo")
@ConditionalOnProperty(name = "app.demo-reset.enabled", havingValue = "true")
@Tag(name = "demo", description = "デモ用データの API")
public class DemoResetController {

    private final DemoResetService demoResetService;

    public DemoResetController(DemoResetService demoResetService) {
        this.demoResetService = demoResetService;
    }

    /**
     * データを、起動した直後の状態に戻す.
     *
     * @return 204 No Content
     */
    @PostMapping
    @Operation(summary = "開始の状態に戻す", description = "登録したデータをすべて消し、起動した直後の状態に戻します")
    public ResponseEntity<Void> reset() {
        demoResetService.reset();
        return ResponseEntity.noContent().build();
    }
}
