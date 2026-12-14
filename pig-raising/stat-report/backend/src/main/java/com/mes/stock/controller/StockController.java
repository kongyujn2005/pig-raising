package com.mes.stock.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mes.common.QueryHelper;
import com.mes.common.Result;
import com.mes.stock.entity.MaterialBatch;
import com.mes.stock.entity.StockTxn;
import com.mes.stock.mapper.MaterialBatchMapper;
import com.mes.stock.mapper.StockTxnMapper;
import com.mes.stock.service.StockService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 物料管控：库存查询、领料出库、入库、批次与流水
 */
@RestController
@RequestMapping("/stock")
public class StockController {

    private final StockService stockService;
    private final MaterialBatchMapper batchMapper;
    private final StockTxnMapper txnMapper;

    public StockController(StockService stockService, MaterialBatchMapper batchMapper,
                           StockTxnMapper txnMapper) {
        this.stockService = stockService;
        this.batchMapper = batchMapper;
        this.txnMapper = txnMapper;
    }

    @GetMapping("/inventory/page")
    public Result<IPage<Map<String, Object>>> inventoryPage(
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long materialId,
            @RequestParam(required = false) Long warehouseId) {
        return Result.ok(stockService.pageInventory(page, size, materialId, warehouseId));
    }

    @GetMapping("/inventory/list")
    public Result<List<Map<String, Object>>> inventoryList() {
        return Result.ok(stockService.inventoryList());
    }

    @GetMapping("/alert")
    public Result<List<Map<String, Object>>> alerts() {
        return Result.ok(stockService.materialAlerts());
    }

    @PostMapping("/issue")
    public Result<StockTxn> issue(@RequestBody IssueRequest request) {
        return Result.ok("领料出库成功", stockService.issue(request.getWorkOrderId(), request.getMaterialId(),
                request.getWarehouseId(), request.getBatchNo(), request.getQty(), request.getRemark()));
    }

    @PostMapping("/receive")
    public Result<StockTxn> receive(@RequestBody ReceiveRequest request) {
        return Result.ok("入库成功", stockService.receive(request.getMaterialId(), request.getWarehouseId(),
                request.getBatchNo(), request.getQty(), request.getRefNo(), request.getRemark()));
    }

    @GetMapping("/txn/page")
    public Result<IPage<StockTxn>> txnPage(@RequestParam Map<String, Object> params) {
        QueryWrapper<StockTxn> wrapper = QueryHelper.wrapper(params, java.util.Collections.singleton("txnNo"));
        wrapper.orderByDesc("txn_time");
        return Result.ok(txnMapper.selectPage(QueryHelper.page(params), wrapper));
    }

    @GetMapping("/txn/list")
    public Result<List<Map<String, Object>>> txnList(
            @RequestParam(required = false) Long materialId,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) String refNo,
            @RequestParam(defaultValue = "100") int limit) {
        return Result.ok(stockService.txnList(materialId, batchNo, refNo, limit));
    }

    @GetMapping("/batch/page")
    public Result<IPage<MaterialBatch>> batchPage(@RequestParam Map<String, Object> params) {
        QueryWrapper<MaterialBatch> wrapper = QueryHelper.wrapper(params,
                java.util.Collections.singleton("batchNo"));
        wrapper.orderByDesc("in_date");
        return Result.ok(batchMapper.selectPage(QueryHelper.page(params), wrapper));
    }

    @GetMapping("/batch/list")
    public Result<List<MaterialBatch>> batchList(@RequestParam(required = false) Long materialId) {
        QueryWrapper<MaterialBatch> wrapper = new QueryWrapper<>();
        if (materialId != null) {
            wrapper.eq("material_id", materialId);
        }
        wrapper.orderByDesc("in_date");
        return Result.ok(batchMapper.selectList(wrapper));
    }

    public static class IssueRequest {
        private Long workOrderId;
        private Long materialId;
        private Long warehouseId;
        private String batchNo;
        private Integer qty;
        private String remark;

        public Long getWorkOrderId() {
            return workOrderId;
        }

        public void setWorkOrderId(Long workOrderId) {
            this.workOrderId = workOrderId;
        }

        public Long getMaterialId() {
            return materialId;
        }

        public void setMaterialId(Long materialId) {
            this.materialId = materialId;
        }

        public Long getWarehouseId() {
            return warehouseId;
        }

        public void setWarehouseId(Long warehouseId) {
            this.warehouseId = warehouseId;
        }

        public String getBatchNo() {
            return batchNo;
        }

        public void setBatchNo(String batchNo) {
            this.batchNo = batchNo;
        }

        public Integer getQty() {
            return qty;
        }

        public void setQty(Integer qty) {
            this.qty = qty;
        }

        public String getRemark() {
            return remark;
        }

        public void setRemark(String remark) {
            this.remark = remark;
        }
    }

    public static class ReceiveRequest {
        private Long materialId;
        private Long warehouseId;
        private String batchNo;
        private Integer qty;
        private String refNo;
        private String remark;

        public Long getMaterialId() {
            return materialId;
        }

        public void setMaterialId(Long materialId) {
            this.materialId = materialId;
        }

        public Long getWarehouseId() {
            return warehouseId;
        }

        public void setWarehouseId(Long warehouseId) {
            this.warehouseId = warehouseId;
        }

        public String getBatchNo() {
            return batchNo;
        }

        public void setBatchNo(String batchNo) {
            this.batchNo = batchNo;
        }

        public Integer getQty() {
            return qty;
        }

        public void setQty(Integer qty) {
            this.qty = qty;
        }

        public String getRefNo() {
            return refNo;
        }

        public void setRefNo(String refNo) {
            this.refNo = refNo;
        }

        public String getRemark() {
            return remark;
        }

        public void setRemark(String remark) {
            this.remark = remark;
        }
    }
}
