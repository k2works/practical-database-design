package com.example.pms.infrastructure.in.rest.dto;

import com.example.pms.application.port.in.command.IssueStockCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 出庫登録リクエスト DTO.
 */
@Data
public class IssueStockRequest {

    @NotBlank(message = "品目コードは必須です")
    private String itemCode;

    @NotBlank(message = "場所コードは必須です")
    private String locationCode;

    @Schema(description = "出庫日（省略時は当日）")
    private LocalDate issueDate;

    @NotNull(message = "出庫数量は必須です")
    @Positive(message = "出庫数量は正の値である必要があります")
    private BigDecimal quantity;

    private String staffCode;

    /**
     * コマンドに変換する.
     *
     * @return IssueStockCommand
     */
    public IssueStockCommand toCommand() {
        return new IssueStockCommand(itemCode, locationCode, issueDate, quantity, staffCode);
    }
}
