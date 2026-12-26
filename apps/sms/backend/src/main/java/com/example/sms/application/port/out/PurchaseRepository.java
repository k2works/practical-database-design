package com.example.sms.application.port.out;

import com.example.sms.domain.model.common.PageResult;
import com.example.sms.domain.model.purchase.Purchase;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 仕入リポジトリ（Output Port）.
 */
public interface PurchaseRepository {

    void save(Purchase purchase);

    Optional<Purchase> findById(Integer id);

    Optional<Purchase> findByIdWithDetails(Integer id);

    Optional<Purchase> findByPurchaseNumber(String purchaseNumber);

    Optional<Purchase> findWithDetailsByPurchaseNumber(String purchaseNumber);

    List<Purchase> findByReceivingId(Integer receivingId);

    List<Purchase> findBySupplierCode(String supplierCode);

    List<Purchase> findByPurchaseDateBetween(LocalDate from, LocalDate to);

    List<Purchase> findAll();

    PageResult<Purchase> findWithPagination(int page, int size, String keyword);

    void update(Purchase purchase);

    void deleteById(Integer id);

    void deleteAll();

    /**
     * 指定プレフィックスで始まる仕入番号の最大値を取得.
     *
     * @param prefix 仕入番号プレフィックス（例: PUR-20260110-）
     * @return 最大仕入番号（存在しない場合は empty）
     */
    Optional<String> findMaxPurchaseNumberByPrefix(String prefix);
}
