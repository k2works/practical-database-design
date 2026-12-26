package com.example.pms.domain.exception;

/**
 * 納入場所が指定されていない発注を入荷しようとした例外.
 */
@SuppressWarnings("PMD.MissingSerialVersionUID")
public class DeliveryLocationNotSpecifiedException extends DomainException {

    public DeliveryLocationNotSpecifiedException(String orderNumber, Integer lineNumber) {
        super(String.format("納入場所が指定されていない発注は入荷できません: %s 行 %d", orderNumber, lineNumber));
    }
}
