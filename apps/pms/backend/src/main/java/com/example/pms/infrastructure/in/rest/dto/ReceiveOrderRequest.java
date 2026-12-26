package com.example.pms.infrastructure.in.rest.dto;

import com.example.pms.application.port.in.command.ReceiveOrderCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 入荷登録リクエスト DTO.
 */
@Data
public class ReceiveOrderRequest {

    @NotBlank(message = "発注番号は必須です")
    private String purchaseOrderNumber;

    @NotNull(message = "発注行番号は必須です")
    private Integer lineNumber;

    @Schema(description = "入荷日（省略時は当日）")
    private LocalDate receivingDate;

    @NotNull(message = "入荷数量は必須です")
    @Positive(message = "入荷数量は正の値である必要があります")
    private BigDecimal quantity;

    private String receiverCode;

    private String remarks;

    /**
     * コマンドに変換する.
     *
     * @return ReceiveOrderCommand
     */
    public ReceiveOrderCommand toCommand() {
        return new ReceiveOrderCommand(
            purchaseOrderNumber, lineNumber, receivingDate, quantity, receiverCode, remarks);
    }
}
