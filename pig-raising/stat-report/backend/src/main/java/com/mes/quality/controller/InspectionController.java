package com.mes.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mes.basic.entity.Process;
import com.mes.basic.mapper.ProcessMapper;
import com.mes.common.AuthContext;
import com.mes.common.BizException;
import com.mes.common.CrudController;
import com.mes.common.NoUtil;
import com.mes.common.Result;
import com.mes.quality.entity.Defect;
import com.mes.quality.entity.Inspection;
import com.mes.quality.mapper.DefectMapper;
import com.mes.quality.mapper.InspectionMapper;
import com.mes.work.entity.WorkOrderTask;
import com.mes.work.mapper.WorkOrderTaskMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 质量检验：录入检验单与缺陷明细，支持按工单查看
 */
@RestController
@RequestMapping("/inspection")
public class InspectionController extends CrudController<Inspection> {

    private final InspectionMapper inspectionMapper;
    private final DefectMapper defectMapper;
    private final WorkOrderTaskMapper taskMapper;
    private final ProcessMapper processMapper;

    public InspectionController(InspectionMapper mapper, DefectMapper defectMapper,
                                WorkOrderTaskMapper taskMapper, ProcessMapper processMapper) {
        super(mapper);
        this.inspectionMapper = mapper;
        this.defectMapper = defectMapper;
        this.taskMapper = taskMapper;
        this.processMapper = processMapper;
    }

    @Override
    protected Set<String> likeFields() {
        return Collections.singleton("inspectNo");
    }

    @Override
    protected String defaultOrder() {
        return "inspect_time";
    }

    /** 新增检验单（可带缺陷明细），自动生成检验单号并计算不良数 */
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public Result<Inspection> create(@RequestBody InspectionRequest request) {
        if (request.getInspectQty() == null || request.getInspectQty() <= 0) {
            throw new BizException("请填写检验数量");
        }
        int inspectQty = request.getInspectQty();
        int qualified = request.getQualifiedQty() == null ? inspectQty : request.getQualifiedQty();
        if (qualified < 0 || qualified > inspectQty) {
            throw new BizException("合格数量必须在 0 到检验数量之间");
        }
        int defectQty = inspectQty - qualified;

        Inspection inspection = new Inspection();
        inspection.setInspectNo(NoUtil.generate("QC"));
        inspection.setWorkOrderId(request.getWorkOrderId());
        inspection.setTaskId(request.getTaskId());
        inspection.setMaterialId(request.getMaterialId());
        inspection.setBatchNo(request.getBatchNo());
        inspection.setInspectQty(inspectQty);
        inspection.setQualifiedQty(qualified);
        inspection.setDefectQty(defectQty);
        String result = request.getResult();
        if (result == null || result.isEmpty()) {
            BigDecimal rate = BigDecimal.valueOf(defectQty)
                    .divide(BigDecimal.valueOf(inspectQty), 4, RoundingMode.HALF_UP);
            result = rate.compareTo(new BigDecimal("0.05")) > 0 ? "FAIL" : "PASS";
        }
        inspection.setResult(result);
        inspection.setInspector(AuthContext.name());
        inspection.setInspectTime(LocalDateTime.now());
        inspection.setRemark(request.getRemark());
        inspectionMapper.insert(inspection);

        if (request.getDefects() != null) {
            for (DefectRequest item : request.getDefects()) {
                if (item.getQty() == null || item.getQty() <= 0) {
                    continue;
                }
                Defect defect = new Defect();
                defect.setInspectionId(inspection.getId());
                defect.setDefectType(item.getDefectType());
                defect.setQty(item.getQty());
                defect.setDescription(item.getDescription());
                defect.setImageUrl(item.getImageUrl());
                defect.setCreateTime(LocalDateTime.now());
                defectMapper.insert(defect);
            }
        }
        return Result.ok("检验单已保存", inspection);
    }

    /** 检验单详情（含缺陷明细） */
    @GetMapping("/{id}/detail")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        Inspection inspection = inspectionMapper.selectById(id);
        if (inspection == null) {
            return Result.fail("检验单不存在");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("inspection", inspection);
        data.put("defects", defectMapper.selectList(new QueryWrapper<Defect>()
                .eq("inspection_id", id).orderByDesc("id")));
        return Result.ok(data);
    }

    /** 按工单查询检验记录（含缺陷汇总） */
    @GetMapping("/by-order/{workOrderId}")
    public Result<List<Map<String, Object>>> byOrder(@PathVariable Long workOrderId) {
        List<Inspection> inspections = inspectionMapper.selectList(new QueryWrapper<Inspection>()
                .eq("work_order_id", workOrderId).orderByDesc("inspect_time"));
        List<Map<String, Object>> rows = inspections.stream().map(this::enrich).collect(Collectors.toList());
        return Result.ok(rows);
    }

    private Map<String, Object> enrich(Inspection inspection) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", inspection.getId());
        row.put("inspectNo", inspection.getInspectNo());
        row.put("workOrderId", inspection.getWorkOrderId());
        row.put("taskId", inspection.getTaskId());
        row.put("materialId", inspection.getMaterialId());
        row.put("batchNo", inspection.getBatchNo());
        row.put("inspectQty", inspection.getInspectQty());
        row.put("qualifiedQty", inspection.getQualifiedQty());
        row.put("defectQty", inspection.getDefectQty());
        row.put("result", inspection.getResult());
        row.put("inspector", inspection.getInspector());
        row.put("inspectTime", inspection.getInspectTime());
        row.put("remark", inspection.getRemark());
        if (inspection.getTaskId() != null) {
            WorkOrderTask task = taskMapper.selectById(inspection.getTaskId());
            if (task != null) {
                Process process = processMapper.selectById(task.getProcessId());
                row.put("processName", process == null ? null : process.getName());
            }
        }
        List<Defect> defects = defectMapper.selectList(new QueryWrapper<Defect>()
                .eq("inspection_id", inspection.getId()));
        row.put("defects", defects);
        return row;
    }

    public static class DefectRequest {
        private String defectType;
        private Integer qty;
        private String description;
        private String imageUrl;

        public String getDefectType() {
            return defectType;
        }

        public void setDefectType(String defectType) {
            this.defectType = defectType;
        }

        public Integer getQty() {
            return qty;
        }

        public void setQty(Integer qty) {
            this.qty = qty;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }
    }

    public static class InspectionRequest {
        private Long workOrderId;
        private Long taskId;
        private Long materialId;
        private String batchNo;
        private Integer inspectQty;
        private Integer qualifiedQty;
        private String result;
        private String remark;
        private List<DefectRequest> defects;

        public Long getWorkOrderId() {
            return workOrderId;
        }

        public void setWorkOrderId(Long workOrderId) {
            this.workOrderId = workOrderId;
        }

        public Long getTaskId() {
            return taskId;
        }

        public void setTaskId(Long taskId) {
            this.taskId = taskId;
        }

        public Long getMaterialId() {
            return materialId;
        }

        public void setMaterialId(Long materialId) {
            this.materialId = materialId;
        }

        public String getBatchNo() {
            return batchNo;
        }

        public void setBatchNo(String batchNo) {
            this.batchNo = batchNo;
        }

        public Integer getInspectQty() {
            return inspectQty;
        }

        public void setInspectQty(Integer inspectQty) {
            this.inspectQty = inspectQty;
        }

        public Integer getQualifiedQty() {
            return qualifiedQty;
        }

        public void setQualifiedQty(Integer qualifiedQty) {
            this.qualifiedQty = qualifiedQty;
        }

        public String getResult() {
            return result;
        }

        public void setResult(String result) {
            this.result = result;
        }

        public String getRemark() {
            return remark;
        }

        public void setRemark(String remark) {
            this.remark = remark;
        }

        public List<DefectRequest> getDefects() {
            return defects;
        }

        public void setDefects(List<DefectRequest> defects) {
            this.defects = defects;
        }
    }
}
