package com.example.pms.domain.exception;

/**
 * 発注が見つからない例外.
 */
@SuppressWarnings("PMD.MissingSerialVersionUID")
public class PurchaseOrderNotFoundException extends DomainException {

    public PurchaseOrderNotFoundException(String orderNumber) {
        super("発注が見つかりません: " + orderNumber);
    }

    public PurchaseOrderNotFoundException(String orderNumber, Integer lineNumber) {
        super(String.format("発注明細が見つかりません: %s 行 %d", orderNumber, lineNumber));
    }
}
