package com.example.pms.infrastructure.in.rest.dto;

import com.example.pms.domain.model.purchase.Receiving;
import com.example.pms.domain.model.purchase.ReceivingType;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 入荷レスポンス DTO.
 */
@Value
@Builder
public class ReceivingResponse {
    String receivingNumber;
    String purchaseOrderNumber;
    Integer lineNumber;
    LocalDate receivingDate;
    ReceivingType receivingType;
    String itemCode;
    BigDecimal quantity;
    String receiverCode;
    String remarks;

    /**
     * ドメインモデルからレスポンスを作成する.
     *
     * @param receiving 入荷受入
     * @return ReceivingResponse
     */
    public static ReceivingResponse from(Receiving receiving) {
        return ReceivingResponse.builder()
            .receivingNumber(receiving.getReceivingNumber())
            .purchaseOrderNumber(receiving.getPurchaseOrderNumber())
            .lineNumber(receiving.getLineNumber())
            .receivingDate(receiving.getReceivingDate())
            .receivingType(receiving.getReceivingType())
            .itemCode(receiving.getItemCode())
            .quantity(receiving.getReceivingQuantity())
            .receiverCode(receiving.getReceiverCode())
            .remarks(receiving.getRemarks())
            .build();
    }
}
