package com.example.sms.application.port.out;

import com.example.sms.domain.model.common.PageResult;
import com.example.sms.domain.model.inventory.Stocktaking;
import com.example.sms.domain.model.inventory.StocktakingStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 棚卸リポジトリ（Output Port）.
 */
public interface StocktakingRepository {

    void save(Stocktaking stocktaking);

    PageResult<Stocktaking> findWithPagination(int page, int size, String keyword, StocktakingStatus status);

    Optional<Stocktaking> findById(Integer id);

    Optional<Stocktaking> findByStocktakingNumber(String stocktakingNumber);

    Optional<Stocktaking> findWithDetailsByStocktakingNumber(String stocktakingNumber);

    List<Stocktaking> findByWarehouseCode(String warehouseCode);

    List<Stocktaking> findByStatus(StocktakingStatus status);

    List<Stocktaking> findByStocktakingDateBetween(LocalDate from, LocalDate to);

    List<Stocktaking> findAll();

    void update(Stocktaking stocktaking);

    void deleteById(Integer id);

    void deleteAll();

    /**
     * 指定プレフィックスで始まる棚卸番号の最大値を取得.
     *
     * @param prefix 棚卸番号プレフィックス（例: STK-20260110-）
     * @return 最大棚卸番号（存在しない場合は empty）
     */
    Optional<String> findMaxStocktakingNumberByPrefix(String prefix);
}
