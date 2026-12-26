package com.example.pms.domain.model.inventory;

import com.example.pms.domain.exception.InsufficientInventoryException;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 在庫情報.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Stock {
    private Integer id;
    private String locationCode;
    private String itemCode;
    private BigDecimal stockQuantity;
    private BigDecimal passedQuantity;
    private BigDecimal defectiveQuantity;
    private BigDecimal uninspectedQuantity;
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    // 楽観ロック用バージョン
    @Builder.Default
    private Integer version = 1;

    /**
     * 合格品を受け入れる.
     *
     * @param quantity 受け入れる数量
     */
    public void receive(BigDecimal quantity) {
        stockQuantity = stockQuantity.add(quantity);
        passedQuantity = passedQuantity.add(quantity);
    }

    /**
     * 合格品を払い出す. 不良品と未検査品は払い出せない.
     *
     * @param quantity 払い出す数量
     */
    public void issue(BigDecimal quantity) {
        if (passedQuantity.compareTo(quantity) < 0) {
            throw new InsufficientInventoryException(itemCode, quantity, passedQuantity);
        }
        stockQuantity = stockQuantity.subtract(quantity);
        passedQuantity = passedQuantity.subtract(quantity);
    }

    public static Stock empty(String locationCode, String itemCode) {
        return Stock.builder()
                .locationCode(locationCode)
                .itemCode(itemCode)
                .stockQuantity(BigDecimal.ZERO)
                .passedQuantity(BigDecimal.ZERO)
                .defectiveQuantity(BigDecimal.ZERO)
                .uninspectedQuantity(BigDecimal.ZERO)
                .build();
    }
}
