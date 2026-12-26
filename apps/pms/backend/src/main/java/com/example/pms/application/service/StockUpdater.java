package com.example.pms.application.service;

import com.example.pms.application.port.out.StockRepository;
import com.example.pms.domain.exception.ConcurrentUpdateException;
import com.example.pms.domain.model.inventory.Stock;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

/**
 * 場所と品目の在庫を読み、変更し、楽観ロックで保存する.
 */
@Component
class StockUpdater {

    private final StockRepository stockRepository;

    StockUpdater(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    /**
     * 在庫を変更する. 在庫の行が無ければ 0 から始める.
     *
     * @param locationCode 場所コード
     * @param itemCode 品目コード
     * @param change 在庫への変更
     */
    void update(String locationCode, String itemCode, Consumer<Stock> change) {
        Stock stock = stockRepository.findByLocationAndItem(locationCode, itemCode)
            .orElseGet(() -> Stock.empty(locationCode, itemCode));
        change.accept(stock);
        stock.setUpdatedBy("system");

        if (stock.getId() == null) {
            stock.setCreatedBy("system");
            stockRepository.save(stock);
        } else if (!stockRepository.adjust(stock, stock.getVersion())) {
            throw new ConcurrentUpdateException("在庫 " + locationCode + " " + itemCode);
        }
    }
}
