package com.example.fas.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.fas.application.port.in.JournalUseCase;
import com.example.fas.application.port.in.command.CreateJournalCommand;
import com.example.fas.application.port.in.command.CreateJournalCommand.DebitCreditCommand;
import com.example.fas.application.port.in.command.CreateJournalCommand.JournalDetailCommand;
import com.example.fas.application.port.in.dto.JournalImportResult;
import com.example.fas.application.port.in.dto.JournalResponse;
import com.example.fas.application.port.in.dto.TrialBalanceResponse;
import com.example.fas.application.port.in.dto.TrialBalanceResponse.TrialBalanceLineResponse;
import com.example.fas.application.service.JournalCorrectionService;
import com.example.fas.domain.model.account.DebitCreditType;
import com.example.fas.domain.model.journal.Journal;
import com.example.fas.domain.model.journal.JournalDebitCreditDetail;
import com.example.fas.domain.model.journal.JournalDetail;
import com.example.fas.domain.model.journal.JournalVoucherType;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/**
 * 仕訳の残高反映統合テスト.
 * 仕訳を登録・訂正・削除する経路ごとに、日次残高・月次残高・試算表への反映を検証する。
 */
@DisplayName("仕訳の残高反映統合テスト")
class JournalBalanceIntegrationTest extends IntegrationTestBase {

    private static final String API_PATH = "/api/journals";

    @Autowired
    private JournalUseCase journalUseCase;

    @Autowired
    private JournalCorrectionService journalCorrectionService;

    @BeforeEach
    void setUp() {
        cleanupTransactionData();
    }

    @AfterEach
    void tearDown() {
        cleanupTransactionData();
    }

    @Test
    @DisplayName("仕訳を登録すると日次残高・月次残高・試算表に反映される")
    void shouldReflectCreatedJournals() {
        createCashSales(LocalDate.of(2025, 1, 15), "10000", "売上1");
        createCashSales(LocalDate.of(2025, 1, 15), "2000", "売上2");
        createCashSales(LocalDate.of(2025, 1, 22), "300", "売上3");
        createCashSales(LocalDate.of(2025, 2, 1), "40", "翌月の売上");

        assertThat(dailyAmount("借方金額", LocalDate.of(2025, 1, 15), "11110"))
                .isEqualByComparingTo("12000");
        assertTrialBalance(1, "12300");
        assertTrialBalance(2, "40");
    }

    @Test
    @DisplayName("月初残高がある月に登録すると月末残高に加算される")
    void shouldKeepOpeningBalance() {
        jdbcTemplate.update("INSERT INTO \"月次勘定科目残高\" "
                + "(\"決算期\", \"月度\", \"勘定科目コード\", \"月初残高\", \"月末残高\") "
                + "VALUES (2025, 1, '11110', 5000, 5000)");

        createCashSales(LocalDate.of(2025, 1, 15), "10000", "売上");

        TrialBalanceLineResponse cash = trialBalanceLine(1, "11110");
        assertThat(cash.getOpeningBalance()).isEqualByComparingTo("5000");
        assertThat(cash.getClosingBalance()).isEqualByComparingTo("15000");
    }

    @Test
    @DisplayName("仕訳を取り消すと赤伝の起票日の残高に反映される")
    void shouldReflectCancelledJournal() {
        LocalDate today = LocalDate.now();
        JournalResponse journal = createCashSales(today, "10000", "取消対象");

        getRestClient().post()
                .uri(API_PATH + "/" + journal.getJournalVoucherNumber() + "/cancel")
                .retrieve().toBodilessEntity();

        assertThat(dailyAmount("借方金額", today, "11110")).isEqualByComparingTo("10000");
        assertThat(dailyAmount("貸方金額", today, "11110")).isEqualByComparingTo("10000");
    }

    @Test
    @DisplayName("仕訳を削除すると残高から取り除かれる")
    void shouldRemoveDeletedJournal() {
        createCashSales(LocalDate.of(2025, 1, 15), "10000", "残す仕訳");
        JournalResponse journal = createCashSales(LocalDate.of(2025, 1, 15), "2000", "削除する仕訳");

        getRestClient().delete()
                .uri(API_PATH + "/" + journal.getJournalVoucherNumber())
                .retrieve().toBodilessEntity();

        assertThat(dailyAmount("借方金額", LocalDate.of(2025, 1, 15), "11110"))
                .isEqualByComparingTo("10000");
        assertTrialBalance(1, "10000");
    }

    @Test
    @DisplayName("CSV で取り込んだ仕訳も残高に反映される")
    void shouldReflectImportedJournals() {
        String csv = """
                2025-01-15,借方,11110,,,10000,現金売上
                2025-01-15,貸方,41110,,,10000,現金売上
                """;

        JournalImportResult result = journalUseCase.importJournalsFromCsv(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)), false, true);

        assertThat(result.getErrors()).isEmpty();
        assertTrialBalance(1, "10000");
    }

    @Test
    @DisplayName("赤黒訂正の赤伝と黒伝も残高に反映される")
    void shouldReflectCorrectedJournals() {
        LocalDate today = LocalDate.now();
        journalCorrectionService.correctJournal(
                createCashSales(today, "10000", "訂正対象").getJournalVoucherNumber(),
                blackSlip(today, new BigDecimal("8000")));

        assertThat(dailyAmount("借方金額", today, "11110")).isEqualByComparingTo("18000");
        assertThat(dailyAmount("貸方金額", today, "11110")).isEqualByComparingTo("10000");
    }

    private Journal blackSlip(LocalDate postingDate, BigDecimal amount) {
        return Journal.builder()
                .journalVoucherNumber("BLACK0001")
                .postingDate(postingDate)
                .entryDate(postingDate)
                .voucherType(JournalVoucherType.NORMAL)
                .closingJournalFlag(false)
                .singleEntryFlag(false)
                .periodicPostingFlag(false)
                .redSlipFlag(false)
                .details(List.of(JournalDetail.builder()
                        .journalVoucherNumber("BLACK0001")
                        .lineNumber(1)
                        .lineSummary("訂正後")
                        .debitCreditDetails(List.of(
                                blackSlipLine(DebitCreditType.DEBIT, "11110", amount),
                                blackSlipLine(DebitCreditType.CREDIT, "41110", amount)))
                        .build()))
                .build();
    }

    private JournalDebitCreditDetail blackSlipLine(
            DebitCreditType type, String accountCode, BigDecimal amount) {
        return JournalDebitCreditDetail.builder()
                .journalVoucherNumber("BLACK0001")
                .lineNumber(1)
                .debitCreditType(type)
                .accountCode(accountCode)
                .amount(amount)
                .build();
    }

    private BigDecimal dailyAmount(String column, LocalDate postingDate, String accountCode) {
        return jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(\"" + column + "\"), 0) FROM \"日次勘定科目残高\" "
                        + "WHERE \"起票日\" = ? AND \"勘定科目コード\" = ?",
                BigDecimal.class, postingDate, accountCode);
    }

    /** 現金（借方）と売上（貸方）が同額で試算表に載っていることを検証する. */
    private void assertTrialBalance(int month, String amount) {
        assertThat(trialBalanceLine(month, "11110").getDebitTotal())
                .isEqualByComparingTo(amount);
        assertThat(trialBalanceLine(month, "41110").getCreditTotal())
                .isEqualByComparingTo(amount);
    }

    private TrialBalanceLineResponse trialBalanceLine(int month, String accountCode) {
        TrialBalanceResponse response = getRestClient()
                .get()
                .uri("/api/balances/trial-balance?fiscalYear=2025&month=" + month)
                .retrieve()
                .body(TrialBalanceResponse.class);
        assertThat(response).isNotNull();
        return response.getLines().stream()
                .filter(line -> accountCode.equals(line.getAccountCode()))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        month + " 月の試算表に " + accountCode + " がありません"));
    }

    /** 現金売上の仕訳を API 経由で登録する. */
    private JournalResponse createCashSales(LocalDate postingDate, String amount, String summary) {
        CreateJournalCommand request = new CreateJournalCommand(
                postingDate, null, null, null, null, null, null, null,
                List.of(new JournalDetailCommand(summary, List.of(
                        line("借方", "11110", amount),
                        line("貸方", "41110", amount)))));
        return getRestClient()
                .post()
                .uri(API_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(JournalResponse.class);
    }

    private DebitCreditCommand line(String debitCredit, String accountCode, String amount) {
        return new DebitCreditCommand(debitCredit, accountCode, null, null, new BigDecimal(amount),
                null, null, null, null, null, null, null, null);
    }
}
