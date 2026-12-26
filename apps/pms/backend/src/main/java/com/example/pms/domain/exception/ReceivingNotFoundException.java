package com.example.pms.domain.exception;

/**
 * 入荷が見つからない例外.
 */
@SuppressWarnings("PMD.MissingSerialVersionUID")
public class ReceivingNotFoundException extends DomainException {

    public ReceivingNotFoundException(String receivingNumber) {
        super("入荷が見つかりません: " + receivingNumber);
    }
}
