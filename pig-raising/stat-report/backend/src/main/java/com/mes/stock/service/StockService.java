package com.mes.stock.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.basic.entity.Material;
import com.mes.basic.entity.Warehouse;
import com.mes.basic.mapper.MaterialMapper;
import com.mes.basic.mapper.WarehouseMapper;
import com.mes.common.AuthContext;
import com.mes.common.BizException;
import com.mes.common.NoUtil;
import com.mes.stock.entity.Inventory;
import com.mes.stock.entity.MaterialBatch;
import com.mes.stock.entity.StockTxn;
import com.mes.stock.mapper.InventoryMapper;
import com.mes.stock.mapper.MaterialBatchMapper;
import com.mes.stock.mapper.StockTxnMapper;
import com.mes.work.entity.WorkOrder;
import com.mes.work.mapper.WorkOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 物料管控：库存、批次、领料出库与入库
 */
@Service
public class StockService {

    private final InventoryMapper inventoryMapper;
    private final MaterialBatchMapper batchMapper;
    private final StockTxnMapper txnMapper;
    private final MaterialMapper materialMapper;
    private final WarehouseMapper warehouseMapper;
    private final WorkOrderMapper workOrderMapper;

    public StockService(InventoryMapper inventoryMapper, MaterialBatchMapper batchMapper,
                        StockTxnMapper txnMapper, MaterialMapper materialMapper,
                        WarehouseMapper warehouseMapper, WorkOrderMapper workOrderMapper) {
        this.inventoryMapper = inventoryMapper;
        this.batchMapper = batchMapper;
        this.txnMapper = txnMapper;
        this.materialMapper = materialMapper;
        this.warehouseMapper = warehouseMapper;
        this.workOrderMapper = workOrderMapper;
    }

    /** 库存分页（补物料与仓库名称） */
    public IPage<Map<String, Object>> pageInventory(Long page, Long size, Long materialId, Long warehouseId) {
        QueryWrapper<Inventory> wrapper = new QueryWrapper<>();
        if (materialId != null) {
            wrapper.eq("material_id", materialId);
        }
        if (warehouseId != null) {
            wrapper.eq("warehouse_id", warehouseId);
        }
        wrapper.orderByAsc("material_id");
        IPage<Inventory> result = inventoryMapper.selectPage(new Page<>(page, size), wrapper);
        return result.convert(this::enrichInventory);
    }

    public List<Map<String, Object>> inventoryList() {
        return inventoryMapper.selectList(new QueryWrapper<Inventory>().orderByAsc("material_id"))
                .stream().map(this::enrichInventory).collect(Collectors.toList());
    }

    /** 物料库存低于安全库存的预警清单 */
    public List<Map<String, Object>> materialAlerts() {
        Map<Long, Integer> stockByMaterial = inventoryMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(Inventory::getMaterialId,
                        Collectors.summingInt(i -> i.getQty() == null ? 0 : i.getQty())));
        List<Map<String, Object>> alerts = new ArrayList<>();
        for (Material material : materialMapper.selectList(null)) {
            int safety = material.getSafetyStock() == null ? 0 : material.getSafetyStock();
            if (safety <= 0) {
                continue;
            }
            int stock = stockByMaterial.getOrDefault(material.getId(), 0);
            if (stock < safety) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("materialId", material.getId());
                row.put("materialCode", material.getCode());
                row.put("materialName", material.getName());
                row.put("stock", stock);
                row.put("safetyStock", safety);
                row.put("gap", safety - stock);
                alerts.add(row);
            }
        }
        return alerts;
    }

    /** 生产领料出库（按批次扣减库存，流水 ref_no 记录工单号以便溯源） */
    @Transactional(rollbackFor = Exception.class)
    public StockTxn issue(Long workOrderId, Long materialId, Long warehouseId, String batchNo, Integer qty,
                          String remark) {
        if (qty == null || qty <= 0) {
            throw new BizException("领料数量必须大于 0");
        }
        WorkOrder workOrder = null;
        if (workOrderId != null) {
            workOrder = workOrderMapper.selectById(workOrderId);
            if (workOrder == null) {
                throw new BizException("工单不存在");
            }
        }
        Inventory inventory = inventoryMapper.selectOne(new QueryWrapper<Inventory>()
                .eq("material_id", materialId).eq("warehouse_id", warehouseId));
        if (inventory == null || inventory.getQty() == null || inventory.getQty() < qty) {
            throw new BizException("库存不足，无法领料");
        }
        String realBatch = batchNo;
        if (realBatch != null && !realBatch.trim().isEmpty()) {
            MaterialBatch batch = batchMapper.selectOne(new QueryWrapper<MaterialBatch>()
                    .eq("batch_no", realBatch));
            if (batch == null) {
                throw new BizException("批次不存在：" + realBatch);
            }
            int remain = batch.getRemainQty() == null ? 0 : batch.getRemainQty();
            if (remain < qty) {
                throw new BizException("批次 " + realBatch + " 剩余数量不足（剩余 " + remain + "）");
            }
            batch.setRemainQty(remain - qty);
            batchMapper.updateById(batch);
        } else {
            realBatch = firstBatchNo(materialId);
        }

        inventory.setQty(inventory.getQty() - qty);
        inventory.setUpdateTime(LocalDateTime.now());
        inventoryMapper.updateById(inventory);

        StockTxn txn = new StockTxn();
        txn.setTxnNo(NoUtil.generate("TXN"));
        txn.setMaterialId(materialId);
        txn.setWarehouseId(warehouseId);
        txn.setBatchNo(realBatch);
        txn.setTxnType("OUT");
        txn.setQty(qty);
        txn.setRefNo(workOrder == null ? "" : workOrder.getOrderNo());
        txn.setOperator(AuthContext.name());
        txn.setTxnTime(LocalDateTime.now());
        txn.setRemark(remark == null || remark.isEmpty() ? "生产领料" : remark);
        txnMapper.insert(txn);
        return txn;
    }

    /** 入库（采购入库 / 完工入库），可按批次记录 */
    @Transactional(rollbackFor = Exception.class)
    public StockTxn receive(Long materialId, Long warehouseId, String batchNo, Integer qty,
                            String refNo, String remark) {
        if (qty == null || qty <= 0) {
            throw new BizException("入库数量必须大于 0");
        }
        Inventory inventory = inventoryMapper.selectOne(new QueryWrapper<Inventory>()
                .eq("material_id", materialId).eq("warehouse_id", warehouseId));
        if (inventory == null) {
            inventory = new Inventory();
            inventory.setMaterialId(materialId);
            inventory.setWarehouseId(warehouseId);
            inventory.setQty(qty);
            inventory.setUpdateTime(LocalDateTime.now());
            inventoryMapper.insert(inventory);
        } else {
            inventory.setQty((inventory.getQty() == null ? 0 : inventory.getQty()) + qty);
            inventory.setUpdateTime(LocalDateTime.now());
            inventoryMapper.updateById(inventory);
        }

        if (batchNo != null && !batchNo.trim().isEmpty()) {
            MaterialBatch batch = batchMapper.selectOne(new QueryWrapper<MaterialBatch>()
                    .eq("batch_no", batchNo));
            if (batch == null) {
                batch = new MaterialBatch();
                batch.setBatchNo(batchNo);
                batch.setMaterialId(materialId);
                batch.setInQty(qty);
                batch.setRemainQty(qty);
                batch.setInDate(LocalDateTime.now());
                batch.setStatus("NORMAL");
                batchMapper.insert(batch);
            } else {
                batch.setInQty((batch.getInQty() == null ? 0 : batch.getInQty()) + qty);
                batch.setRemainQty((batch.getRemainQty() == null ? 0 : batch.getRemainQty()) + qty);
                batchMapper.updateById(batch);
            }
        }

        StockTxn txn = new StockTxn();
        txn.setTxnNo(NoUtil.generate("TXN"));
        txn.setMaterialId(materialId);
        txn.setWarehouseId(warehouseId);
        txn.setBatchNo(batchNo);
        txn.setTxnType("IN");
        txn.setQty(qty);
        txn.setRefNo(refNo == null ? "" : refNo);
        txn.setOperator(AuthContext.name());
        txn.setTxnTime(LocalDateTime.now());
        txn.setRemark(remark == null || remark.isEmpty() ? "入库" : remark);
        txnMapper.insert(txn);
        return txn;
    }

    /** 物料流水（按物料查看全部出入库记录） */
    public List<Map<String, Object>> txnList(Long materialId, String batchNo, String refNo, int limit) {
        QueryWrapper<StockTxn> wrapper = new QueryWrapper<>();
        if (materialId != null) {
            wrapper.eq("material_id", materialId);
        }
        if (batchNo != null && !batchNo.isEmpty()) {
            wrapper.eq("batch_no", batchNo);
        }
        if (refNo != null && !refNo.isEmpty()) {
            wrapper.eq("ref_no", refNo);
        }
        wrapper.orderByDesc("txn_time").last("limit " + Math.max(1, Math.min(limit, 500)));
        return txnMapper.selectList(wrapper).stream().map(this::enrichTxn).collect(Collectors.toList());
    }

    private String firstBatchNo(Long materialId) {
        List<MaterialBatch> batches = batchMapper.selectList(new QueryWrapper<MaterialBatch>()
                .eq("material_id", materialId).orderByDesc("in_date"));
        for (MaterialBatch batch : batches) {
            if (batch.getRemainQty() != null && batch.getRemainQty() > 0) {
                return batch.getBatchNo();
            }
        }
        return null;
    }

    private Map<String, Object> enrichInventory(Inventory inventory) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", inventory.getId());
        row.put("materialId", inventory.getMaterialId());
        row.put("warehouseId", inventory.getWarehouseId());
        row.put("qty", inventory.getQty());
        row.put("updateTime", inventory.getUpdateTime());
        Material material = materialMapper.selectById(inventory.getMaterialId());
        if (material != null) {
            row.put("materialCode", material.getCode());
            row.put("materialName", material.getName());
            row.put("spec", material.getSpec());
            row.put("unit", material.getUnit());
            row.put("safetyStock", material.getSafetyStock());
        }
        Warehouse warehouse = warehouseMapper.selectById(inventory.getWarehouseId());
        if (warehouse != null) {
            row.put("warehouseName", warehouse.getName());
        }
        return row;
    }

    private Map<String, Object> enrichTxn(StockTxn txn) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", txn.getId());
        row.put("txnNo", txn.getTxnNo());
        row.put("materialId", txn.getMaterialId());
        row.put("warehouseId", txn.getWarehouseId());
        row.put("batchNo", txn.getBatchNo());
        row.put("txnType", txn.getTxnType());
        row.put("qty", txn.getQty());
        row.put("refNo", txn.getRefNo());
        row.put("operator", txn.getOperator());
        row.put("txnTime", txn.getTxnTime());
        row.put("remark", txn.getRemark());
        Material material = materialMapper.selectById(txn.getMaterialId());
        if (material != null) {
            row.put("materialCode", material.getCode());
            row.put("materialName", material.getName());
            row.put("unit", material.getUnit());
        }
        Warehouse warehouse = warehouseMapper.selectById(txn.getWarehouseId());
        if (warehouse != null) {
            row.put("warehouseName", warehouse.getName());
        }
        return row;
    }
}
