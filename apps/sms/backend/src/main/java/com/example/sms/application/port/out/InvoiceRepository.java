package com.example.sms.application.port.out;

import com.example.sms.domain.model.common.PageResult;
import com.example.sms.domain.model.invoice.Invoice;
import com.example.sms.domain.model.invoice.InvoiceStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 請求リポジトリ（Output Port）.
 */
public interface InvoiceRepository {

    void save(Invoice invoice);

    Optional<Invoice> findById(Integer id);

    Optional<Invoice> findByIdWithDetails(Integer id);

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    Optional<Invoice> findWithDetailsByInvoiceNumber(String invoiceNumber);

    List<Invoice> findByCustomerCode(String customerCode);

    List<Invoice> findByStatus(InvoiceStatus status);

    List<Invoice> findByInvoiceDateBetween(LocalDate from, LocalDate to);

    List<Invoice> findUnpaidByCustomerCode(String customerCode);

    Optional<Invoice> findLatestByCustomerCode(String customerCode);

    List<Invoice> findAll();

    PageResult<Invoice> findWithPagination(int page, int size, String keyword);

    void update(Invoice invoice);

    void deleteById(Integer id);

    void deleteAll();

    /**
     * 指定プレフィックスで始まる請求番号の最大値を取得.
     *
     * @param prefix 請求番号プレフィックス（例: INV-20260110-）
     * @return 最大請求番号（存在しない場合は empty）
     */
    Optional<String> findMaxInvoiceNumberByPrefix(String prefix);
}
