package com.example.pms.application.service;

import com.example.pms.application.port.in.ReceivingUseCase;
import com.example.pms.application.port.in.command.ReceiveOrderCommand;
import com.example.pms.application.port.out.PurchaseOrderDetailRepository;
import com.example.pms.application.port.out.PurchaseOrderRepository;
import com.example.pms.application.port.out.ReceivingRepository;
import com.example.pms.domain.exception.ConcurrentUpdateException;
import com.example.pms.domain.exception.DeliveryLocationNotSpecifiedException;
import com.example.pms.domain.exception.InvalidOrderStateException;
import com.example.pms.domain.exception.PurchaseOrderNotFoundException;
import com.example.pms.domain.model.common.PageResult;
import com.example.pms.domain.model.purchase.PurchaseOrder;
import com.example.pms.domain.model.purchase.PurchaseOrderDetail;
import com.example.pms.domain.model.purchase.PurchaseOrderStatus;
import com.example.pms.domain.model.purchase.Receiving;
import com.example.pms.domain.model.purchase.ReceivingType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * 入荷受入サービス.
 */
@Service
@Transactional
public class ReceivingService implements ReceivingUseCase {

    private final ReceivingRepository receivingRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderDetailRepository purchaseOrderDetailRepository;
    private final StockUpdater stockUpdater;

    public ReceivingService(
            ReceivingRepository receivingRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            PurchaseOrderDetailRepository purchaseOrderDetailRepository,
            StockUpdater stockUpdater) {
        this.receivingRepository = receivingRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.purchaseOrderDetailRepository = purchaseOrderDetailRepository;
        this.stockUpdater = stockUpdater;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Receiving> getReceivingList(int page, int size, ReceivingType receivingType, String keyword) {
        int offset = page * size;
        String typeValue = receivingType != null ? receivingType.getDisplayName() : null;
        List<Receiving> content = receivingRepository.findWithPagination(offset, size, typeValue, keyword);
        long totalElements = receivingRepository.count(typeValue, keyword);
        return new PageResult<>(content, page, size, totalElements);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Receiving> getAllReceivings() {
        return receivingRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Receiving> getReceiving(String receivingNumber) {
        return receivingRepository.findByReceivingNumber(receivingNumber);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Receiving> getReceivingWithInspections(String receivingNumber) {
        return receivingRepository.findByReceivingNumberWithInspections(receivingNumber);
    }

    @Override
    public Receiving createReceiving(Receiving receiving) {
        // 入荷番号の自動採番
        String receivingNumber = generateReceivingNumber();
        receiving.setReceivingNumber(receivingNumber);
        receiving.setCreatedBy("system");
        receiving.setUpdatedBy("system");

        receivingRepository.save(receiving);
        return receivingRepository.findByReceivingNumber(receivingNumber)
            .orElseThrow(() -> new IllegalStateException("入荷受入の登録に失敗しました"));
    }

    @Override
    public Receiving receiveOrder(ReceiveOrderCommand command) {
        String orderNumber = command.purchaseOrderNumber();
        PurchaseOrder order = purchaseOrderRepository.findByPurchaseOrderNumber(orderNumber)
            .orElseThrow(() -> new PurchaseOrderNotFoundException(orderNumber));
        requireReceivable(order);

        List<PurchaseOrderDetail> details = purchaseOrderDetailRepository.findByPurchaseOrderNumber(orderNumber);
        PurchaseOrderDetail detail = details.stream()
            .filter(d -> d.getLineNumber().equals(command.lineNumber()))
            .findFirst()
            .orElseThrow(() -> new PurchaseOrderNotFoundException(orderNumber, command.lineNumber()));
        if (detail.getDeliveryLocationCode() == null) {
            throw new DeliveryLocationNotSpecifiedException(orderNumber, command.lineNumber());
        }

        detail.receive(command.quantity());
        detail.setUpdatedBy("system");
        if (!purchaseOrderDetailRepository.updateReceived(detail)) {
            throw new ConcurrentUpdateException("発注 " + orderNumber + " 行 " + command.lineNumber());
        }
        boolean allReceived = details.stream().allMatch(d -> Boolean.TRUE.equals(d.getCompletedFlag()));
        purchaseOrderRepository.updateStatus(order.getId(),
            allReceived ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED);
        stockUpdater.update(detail.getDeliveryLocationCode(), detail.getItemCode(),
            stock -> stock.receive(command.quantity()));

        return createReceiving(toReceiving(command, detail));
    }

    private void requireReceivable(PurchaseOrder order) {
        if (order.getStatus() != PurchaseOrderStatus.ORDERED
                && order.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new InvalidOrderStateException(
                order.getPurchaseOrderNumber(),
                order.getStatus().getDisplayName(),
                "発注済 or 一部入荷");
        }
    }

    private Receiving toReceiving(ReceiveOrderCommand command, PurchaseOrderDetail detail) {
        boolean receivedAtOnce = command.quantity().compareTo(detail.getOrderQuantity()) == 0;
        return Receiving.builder()
            .purchaseOrderNumber(command.purchaseOrderNumber())
            .lineNumber(command.lineNumber())
            .receivingDate(command.receivingDate() != null ? command.receivingDate() : LocalDate.now())
            .receiverCode(command.receiverCode())
            .receivingType(receivedAtOnce ? ReceivingType.NORMAL : ReceivingType.SPLIT)
            .itemCode(detail.getItemCode())
            .miscellaneousItemFlag(detail.getMiscellaneousItemFlag())
            .receivingQuantity(command.quantity())
            .remarks(command.remarks())
            .build();
    }

    @Override
    public Receiving updateReceiving(String receivingNumber, Receiving receiving) {
        Receiving existing = receivingRepository.findByReceivingNumber(receivingNumber)
            .orElseThrow(() -> new IllegalArgumentException("入荷受入が見つかりません: " + receivingNumber));

        // 更新対象フィールドを設定
        existing.setPurchaseOrderNumber(receiving.getPurchaseOrderNumber());
        existing.setLineNumber(receiving.getLineNumber());
        existing.setReceivingDate(receiving.getReceivingDate());
        existing.setReceiverCode(receiving.getReceiverCode());
        existing.setReceivingType(receiving.getReceivingType());
        existing.setItemCode(receiving.getItemCode());
        existing.setMiscellaneousItemFlag(receiving.getMiscellaneousItemFlag());
        existing.setReceivingQuantity(receiving.getReceivingQuantity());
        existing.setRemarks(receiving.getRemarks());
        existing.setUpdatedBy("system");

        receivingRepository.update(existing);
        return receivingRepository.findByReceivingNumber(receivingNumber)
            .orElseThrow(() -> new IllegalStateException("入荷受入の更新に失敗しました"));
    }

    @Override
    public void deleteReceiving(String receivingNumber) {
        receivingRepository.deleteByReceivingNumber(receivingNumber);
    }

    /**
     * 入荷番号を自動採番する.
     * 形式: RCV-yyyyMMdd-nnnn
     */
    private String generateReceivingNumber() {
        String datePrefix = "RCV-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-";
        List<Receiving> allReceivings = receivingRepository.findAll();

        int maxSeq = allReceivings.stream()
            .map(Receiving::getReceivingNumber)
            .filter(num -> num != null && num.startsWith(datePrefix))
            .map(num -> {
                String seqStr = num.substring(datePrefix.length());
                try {
                    return Integer.parseInt(seqStr);
                } catch (NumberFormatException e) {
                    return 0;
                }
            })
            .max(Integer::compareTo)
            .orElse(0);

        return datePrefix + String.format("%04d", maxSeq + 1);
    }
}
