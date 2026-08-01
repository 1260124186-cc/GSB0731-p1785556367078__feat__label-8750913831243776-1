package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.BatchTransactionQueryDTO;
import com.rubber.inventory.entity.Batch;
import com.rubber.inventory.vo.BatchTransactionVO;
import com.rubber.inventory.vo.BatchVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface BatchService extends IService<Batch> {

    Batch getOrCreateBatch(String batchNo, String itemType, Long itemId,
                           Long warehouseId, String storageLocation,
                           String sourceType, Long sourceId, String sourceNo,
                           Long supplierId, Long customerId,
                           BigDecimal initialQuantity, String unit, BigDecimal unitPrice,
                           LocalDate productionDate, LocalDate expiryDate,
                           Long operatorId, String remark);

    void recordTransaction(String batchNo, String itemType, Long itemId,
                           Long warehouseId, String storageLocation,
                           String transactionType, String direction,
                           BigDecimal quantity, BigDecimal beforeQuantity,
                           BigDecimal unitPrice,
                           String sourceType, Long sourceId, String sourceNo,
                           Long operatorId, String operatorName, String remark);

    void recordTransactions(List<TransactionCommand> commands);

    void reverseTransactionsBySource(String sourceType, Long sourceId,
                                      Long operatorId, String operatorName, String reason);

    PageResult<BatchVO> pageBatches(String itemType, Long itemId, Long warehouseId,
                                     String batchStatus, String keyword,
                                     Integer current, Integer size);

    BatchVO getBatchDetail(String batchNo);

    List<Map<String, Object>> getBatchTransactions(String batchNo);

    PageResult<BatchTransactionVO> pageTransactions(BatchTransactionQueryDTO queryDTO);

    Map<String, Object> getTransactionStatistics(LocalDate startDate, LocalDate endDate,
                                                  String itemType, Long itemId, Long warehouseId, Long operatorId);

    List<Map<String, Object>> getDailyTrend(LocalDate startDate, LocalDate endDate,
                                             String itemType, Long itemId, Long warehouseId, Long operatorId);

    List<Map<String, Object>> getTypeDistribution(LocalDate startDate, LocalDate endDate,
                                                      String itemType, Long itemId, Long warehouseId, Long operatorId);

    void updateBatchStatus(Long batchId, String status, Long operatorId, String remark);

    void syncBatchQuantity(String batchNo);

    void syncBatchQuantity(List<String> batchNos);

    List<BatchVO> getBatchesByItem(String itemType, Long itemId, Long warehouseId);

    class TransactionCommand {
        private String batchNo;
        private String itemType;
        private Long itemId;
        private Long warehouseId;
        private String storageLocation;
        private String transactionType;
        private String direction;
        private BigDecimal quantity;
        private BigDecimal beforeQuantity;
        private BigDecimal unitPrice;
        private String sourceType;
        private Long sourceId;
        private String sourceNo;
        private Long operatorId;
        private String operatorName;
        private String remark;

        public String getBatchNo() { return batchNo; }
        public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
        public String getItemType() { return itemType; }
        public void setItemType(String itemType) { this.itemType = itemType; }
        public Long getItemId() { return itemId; }
        public void setItemId(Long itemId) { this.itemId = itemId; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getStorageLocation() { return storageLocation; }
        public void setStorageLocation(String storageLocation) { this.storageLocation = storageLocation; }
        public String getTransactionType() { return transactionType; }
        public void setTransactionType(String transactionType) { this.transactionType = transactionType; }
        public String getDirection() { return direction; }
        public void setDirection(String direction) { this.direction = direction; }
        public BigDecimal getQuantity() { return quantity; }
        public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
        public BigDecimal getBeforeQuantity() { return beforeQuantity; }
        public void setBeforeQuantity(BigDecimal beforeQuantity) { this.beforeQuantity = beforeQuantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
        public String getSourceType() { return sourceType; }
        public void setSourceType(String sourceType) { this.sourceType = sourceType; }
        public Long getSourceId() { return sourceId; }
        public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
        public String getSourceNo() { return sourceNo; }
        public void setSourceNo(String sourceNo) { this.sourceNo = sourceNo; }
        public Long getOperatorId() { return operatorId; }
        public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }
        public String getOperatorName() { return operatorName; }
        public void setOperatorName(String operatorName) { this.operatorName = operatorName; }
        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
    }
}
