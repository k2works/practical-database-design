package com.example.fas.application.service;

import com.example.fas.application.port.out.DailyAccountBalanceRepository;
import com.example.fas.application.port.out.MonthlyAccountBalanceRepository;
import com.example.fas.domain.model.account.DebitCreditType;
import com.example.fas.domain.model.balance.DailyAccountBalance;
import com.example.fas.domain.model.balance.MonthlyAccountBalance;
import com.example.fas.domain.model.journal.Journal;
import com.example.fas.domain.model.journal.JournalDebitCreditDetail;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 仕訳を日次・月次の勘定科目残高に反映する.
 *
 * <p>仕訳を保存・削除する処理は、同じトランザクションの中でこのクラスを呼び出す。
 * 決算期と月度には、画面の初期値と同じく起票日の年と月を使う。</p>
 */
@Component
@RequiredArgsConstructor
public class JournalBalanceUpdater {

    private static final String NO_CODE = "";
    private static final String NO_DEPARTMENT = "00000";

    private final DailyAccountBalanceRepository dailyAccountBalanceRepository;
    private final MonthlyAccountBalanceRepository monthlyAccountBalanceRepository;

    /**
     * 登録した仕訳の金額を残高に加算する.
     *
     * @param journal 登録した仕訳（明細を含む）
     */
    @Transactional
    public void add(Journal journal) {
        apply(journal, BigDecimal.ONE);
    }

    /**
     * 削除する仕訳の金額を残高から差し引く.
     *
     * @param journal 削除する仕訳（明細を含む）
     */
    @Transactional
    public void subtract(Journal journal) {
        apply(journal, BigDecimal.ONE.negate());
    }

    private void apply(Journal journal, BigDecimal sign) {
        // 同時に登録される仕訳どうしがデッドロックしないように、更新の順序をそろえる
        List<DailyAccountBalance> movements = journal.getDetails().stream()
                .flatMap(detail -> detail.getDebitCreditDetails().stream())
                .map(line -> toMovement(journal, line, sign))
                .sorted(Comparator.comparing(DailyAccountBalance::getAccountCode)
                        .thenComparing(DailyAccountBalance::getSubAccountCode)
                        .thenComparing(DailyAccountBalance::getDepartmentCode)
                        .thenComparing(DailyAccountBalance::getProjectCode))
                .toList();

        movements.forEach(dailyAccountBalanceRepository::upsert);
        movements.stream()
                .map(this::toMonthly)
                .forEach(monthlyAccountBalanceRepository::upsert);
    }

    private DailyAccountBalance toMovement(
            Journal journal, JournalDebitCreditDetail line, BigDecimal sign) {
        BigDecimal amount = line.getAmount().multiply(sign);
        boolean debit = line.getDebitCreditType() == DebitCreditType.DEBIT;
        return DailyAccountBalance.builder()
                .postingDate(journal.getPostingDate())
                .accountCode(line.getAccountCode())
                .subAccountCode(defaultIfBlank(line.getSubAccountCode(), NO_CODE))
                .departmentCode(defaultIfBlank(line.getDepartmentCode(), NO_DEPARTMENT))
                .projectCode(defaultIfBlank(line.getProjectCode(), NO_CODE))
                .closingJournalFlag(Boolean.TRUE.equals(journal.getClosingJournalFlag()))
                .debitAmount(debit ? amount : BigDecimal.ZERO)
                .creditAmount(debit ? BigDecimal.ZERO : amount)
                .build();
    }

    private MonthlyAccountBalance toMonthly(DailyAccountBalance movement) {
        return MonthlyAccountBalance.builder()
                .fiscalYear(movement.getPostingDate().getYear())
                .month(movement.getPostingDate().getMonthValue())
                .accountCode(movement.getAccountCode())
                .subAccountCode(movement.getSubAccountCode())
                .departmentCode(movement.getDepartmentCode())
                .projectCode(movement.getProjectCode())
                .closingJournalFlag(movement.getClosingJournalFlag())
                .debitAmount(movement.getDebitAmount())
                .creditAmount(movement.getCreditAmount())
                .build();
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
