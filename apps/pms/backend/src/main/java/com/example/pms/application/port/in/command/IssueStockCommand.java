package com.example.pms.application.port.in.command;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 出庫の登録コマンド.
 *
 * @param itemCode 品目コード
 * @param locationCode 場所コード
 * @param issueDate 出庫日（null のときは当日）
 * @param quantity 出庫数量
 * @param staffCode 担当者コード（null のときは system）
 */
public record IssueStockCommand(
    String itemCode,
    String locationCode,
    LocalDate issueDate,
    BigDecimal quantity,
    String staffCode
) {
}
