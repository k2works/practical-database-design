package com.example.pms.domain.exception;

/**
 * 同時更新による競合の例外.
 */
@SuppressWarnings("PMD.MissingSerialVersionUID")
public class ConcurrentUpdateException extends DomainException {

    public ConcurrentUpdateException(String target) {
        super("他の処理が先に更新しました。もう一度実行してください: " + target);
    }
}
