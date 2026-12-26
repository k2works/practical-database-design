package com.example.pms.infrastructure.in.rest;

import com.example.pms.application.port.in.ReceivingUseCase;
import com.example.pms.domain.exception.ReceivingNotFoundException;
import com.example.pms.infrastructure.in.rest.dto.ReceiveOrderRequest;
import com.example.pms.infrastructure.in.rest.dto.ReceivingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 入荷 API Controller.
 */
@RestController
@RequestMapping("/api/receivings")
@Tag(name = "receivings", description = "入荷 API")
public class ReceivingController {

    private final ReceivingUseCase receivingUseCase;

    public ReceivingController(ReceivingUseCase receivingUseCase) {
        this.receivingUseCase = receivingUseCase;
    }

    /**
     * 入荷を取得する.
     *
     * @param receivingNumber 入荷番号
     * @return 入荷
     */
    @GetMapping("/{receivingNumber}")
    @Operation(summary = "入荷の取得")
    public ResponseEntity<ReceivingResponse> getReceiving(@PathVariable String receivingNumber) {
        return receivingUseCase.getReceiving(receivingNumber)
            .map(ReceivingResponse::from)
            .map(ResponseEntity::ok)
            .orElseThrow(() -> new ReceivingNotFoundException(receivingNumber));
    }

    /**
     * 発注に対する入荷を登録する.
     *
     * @param request 登録リクエスト
     * @return 登録した入荷
     */
    @PostMapping
    @Operation(summary = "入荷の登録",
        description = "確定済みの発注に対する入荷を登録し、発注の入荷済数量と納入場所の在庫（合格数）を増やす")
    public ResponseEntity<ReceivingResponse> receiveOrder(@Valid @RequestBody ReceiveOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ReceivingResponse.from(receivingUseCase.receiveOrder(request.toCommand())));
    }
}
