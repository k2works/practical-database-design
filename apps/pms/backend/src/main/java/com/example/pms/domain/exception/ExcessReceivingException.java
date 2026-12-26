package com.example.pms.domain.exception;

import java.math.BigDecimal;

/**
 * 発注残を超える入荷の例外.
 */
@SuppressWarnings("PMD.MissingSerialVersionUID")
public class ExcessReceivingException extends DomainException {

    public ExcessReceivingException(String orderNumber, Integer lineNumber,
            BigDecimal quantity, BigDecimal remaining) {
        super(String.format("発注残を超える入荷はできません: %s 行 %d (入荷: %s, 発注残: %s)",
            orderNumber, lineNumber, quantity, remaining));
    }
}
