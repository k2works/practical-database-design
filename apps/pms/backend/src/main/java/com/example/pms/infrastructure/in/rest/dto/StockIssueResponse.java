package com.example.pms.infrastructure.in.rest.dto;

import com.example.pms.domain.model.inventory.StockAdjustment;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 出庫レスポンス DTO.
 */
@Value
@Builder
public class StockIssueResponse {
    String issueNumber;
    String itemCode;
    String locationCode;
    LocalDate issueDate;
    BigDecimal quantity;
    String staffCode;

    /**
     * 出庫を記録した在庫調整からレスポンスを作成する.
     *
     * @param adjustment 在庫調整
     * @return StockIssueResponse
     */
    public static StockIssueResponse from(StockAdjustment adjustment) {
        return StockIssueResponse.builder()
            .issueNumber(adjustment.getAdjustmentNumber())
            .itemCode(adjustment.getItemCode())
            .locationCode(adjustment.getLocationCode())
            .issueDate(adjustment.getAdjustmentDate())
            .quantity(adjustment.getAdjustmentQuantity().negate())
            .staffCode(adjustment.getAdjusterCode())
            .build();
    }
}
