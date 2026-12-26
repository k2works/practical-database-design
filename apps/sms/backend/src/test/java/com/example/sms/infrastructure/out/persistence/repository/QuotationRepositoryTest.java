package com.example.sms.infrastructure.out.persistence.repository;

import com.example.sms.application.port.out.CustomerRepository;
import com.example.sms.application.port.out.PartnerRepository;
import com.example.sms.application.port.out.QuotationRepository;
import com.example.sms.domain.model.partner.Customer;
import com.example.sms.domain.model.partner.Partner;
import com.example.sms.domain.model.sales.Quotation;
import com.example.sms.domain.model.sales.QuotationStatus;
import com.example.sms.testsetup.BaseIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 見積リポジトリテスト.
 */
@DisplayName("見積リポジトリ")
class QuotationRepositoryTest extends BaseIntegrationTest {

    @Autowired
    private QuotationRepository quotationRepository;

    @Autowired
    private PartnerRepository partnerRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @BeforeEach
    void setUp() {
        quotationRepository.deleteAll();
        customerRepository.deleteAll();
        partnerRepository.deleteAll();

        partnerRepository.save(Partner.builder()
                .partnerCode("C001")
                .partnerName("テスト顧客")
                .isCustomer(true)
                .build());
        customerRepository.save(Customer.builder()
                .customerCode("C001")
                .customerBranchNumber("00")
                .customerName("テスト顧客本社")
                .build());
    }

    @Nested
    @DisplayName("見積番号の最大値")
    class MaxNumber {

        @Test
        @DisplayName("日付に関係なくプレフィックスが一致する番号の最大値を取得できる")
        void canFindMaxNumberByPrefix() {
            quotationRepository.save(createQuotation("QT-20250110-0001", LocalDate.of(2025, 1, 17)));
            quotationRepository.save(createQuotation("QT-20250110-0003", LocalDate.of(2025, 1, 24)));
            quotationRepository.save(createQuotation("QT-20250111-0005", LocalDate.of(2025, 1, 10)));

            assertThat(quotationRepository.findMaxQuotationNumberByPrefix("QT-20250110-"))
                    .contains("QT-20250110-0003");
            assertThat(quotationRepository.findMaxQuotationNumberByPrefix("QT-20250112-")).isEmpty();
        }
    }

    private Quotation createQuotation(String quotationNumber, LocalDate quotationDate) {
        return Quotation.builder()
                .quotationNumber(quotationNumber)
                .quotationDate(quotationDate)
                .customerCode("C001")
                .customerBranchNumber("00")
                .subject("テスト見積")
                .subtotal(BigDecimal.ZERO)
                .taxAmount(BigDecimal.ZERO)
                .totalAmount(BigDecimal.ZERO)
                .status(QuotationStatus.NEGOTIATING)
                .createdBy("test-user")
                .updatedBy("test-user")
                .build();
    }
}
