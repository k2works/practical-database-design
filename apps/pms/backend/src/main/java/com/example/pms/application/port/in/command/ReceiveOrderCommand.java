package com.example.pms.application.port.in.command;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 発注に対する入荷の登録コマンド.
 *
 * @param purchaseOrderNumber 発注番号
 * @param lineNumber 発注行番号
 * @param receivingDate 入荷日（null のときは当日）
 * @param quantity 入荷数量
 * @param receiverCode 入荷担当者コード（null 可）
 * @param remarks 備考（null 可）
 */
public record ReceiveOrderCommand(
    String purchaseOrderNumber,
    Integer lineNumber,
    LocalDate receivingDate,
    BigDecimal quantity,
    String receiverCode,
    String remarks
) {
}
