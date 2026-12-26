package com.example.sms.application.port.out;

import com.example.sms.domain.model.common.PageResult;
import com.example.sms.domain.model.purchase.PurchaseOrder;
import com.example.sms.domain.model.purchase.PurchaseOrderStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 発注リポジトリ（Output Port）.
 */
public interface PurchaseOrderRepository {

    void save(PurchaseOrder purchaseOrder);

    Optional<PurchaseOrder> findById(Integer id);

    Optional<PurchaseOrder> findByIdWithDetails(Integer id);

    Optional<PurchaseOrder> findByPurchaseOrderNumber(String purchaseOrderNumber);

    Optional<PurchaseOrder> findWithDetailsByPurchaseOrderNumber(String purchaseOrderNumber);

    List<PurchaseOrder> findBySupplierCode(String supplierCode);

    List<PurchaseOrder> findByStatus(PurchaseOrderStatus status);

    List<PurchaseOrder> findByOrderDateBetween(LocalDate from, LocalDate to);

    List<PurchaseOrder> findByDesiredDeliveryDateBetween(LocalDate from, LocalDate to);

    List<PurchaseOrder> findAll();

    PageResult<PurchaseOrder> findWithPagination(int page, int size, String keyword);

    void update(PurchaseOrder purchaseOrder);

    void deleteById(Integer id);

    void deleteAll();

    /**
     * 指定プレフィックスで始まる発注番号の最大値を取得.
     *
     * @param prefix 発注番号プレフィックス（例: PO-20260110-）
     * @return 最大発注番号（存在しない場合は empty）
     */
    Optional<String> findMaxPurchaseOrderNumberByPrefix(String prefix);
}
