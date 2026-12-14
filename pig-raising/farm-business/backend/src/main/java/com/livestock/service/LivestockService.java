package com.livestock.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.BusinessException;
import com.livestock.dto.LivestockExportDTO;
import com.livestock.dto.LivestockImportDTO;
import com.livestock.dto.StatusChangeDTO;
import com.livestock.dto.TransferDTO;
import com.livestock.entity.Barn;
import com.livestock.entity.DiseaseReport;
import com.livestock.entity.Livestock;
import com.livestock.entity.LivestockChange;
import com.livestock.entity.Zone;
import com.livestock.mapper.BarnMapper;
import com.livestock.mapper.DiseaseReportMapper;
import com.livestock.mapper.LivestockChangeMapper;
import com.livestock.mapper.LivestockMapper;
import com.livestock.mapper.ZoneMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LivestockService {

    private final LivestockMapper livestockMapper;
    private final LivestockChangeMapper changeMapper;
    private final DiseaseReportMapper diseaseReportMapper;
    private final ZoneMapper zoneMapper;
    private final BarnMapper barnMapper;

    private static final DateTimeFormatter[] DATE_TIME_FORMATS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy/M/d H:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/M/d H:mm")
    };
    private static final DateTimeFormatter[] DATE_FORMATS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy-M-d"),
            DateTimeFormatter.ofPattern("yyyy/M/d")
    };

    public Page<Livestock> page(long current, long size, String earTag, String batchNo,
                                Long zoneId, String status, String category, String variety) {
        LambdaQueryWrapper<Livestock> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(earTag)) {
            wrapper.like(Livestock::getEarTag, earTag);
        }
        if (StringUtils.hasText(batchNo)) {
            wrapper.like(Livestock::getBatchNo, batchNo);
        }
        if (zoneId != null) {
            wrapper.eq(Livestock::getZoneId, zoneId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Livestock::getStatus, status);
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(Livestock::getCategory, category);
        }
        if (StringUtils.hasText(variety)) {
            wrapper.eq(Livestock::getVariety, variety);
        }
        wrapper.orderByDesc(Livestock::getCreateTime);
        Page<Livestock> page = livestockMapper.selectPage(new Page<>(current, size), wrapper);
        page.getRecords().forEach(this::fillAge);
        return page;
    }

    public List<Livestock> list(String status, String category) {
        LambdaQueryWrapper<Livestock> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(Livestock::getStatus, status);
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(Livestock::getCategory, category);
        }
        wrapper.orderByAsc(Livestock::getEarTag);
        List<Livestock> list = livestockMapper.selectList(wrapper);
        list.forEach(this::fillAge);
        return list;
    }

    public void create(Livestock livestock) {
        checkEarTag(livestock.getEarTag(), null);
        if (livestock.getStatus() == null) {
            livestock.setStatus("ACTIVE");
        }
        if (livestock.getEntryTime() == null) {
            livestock.setEntryTime(LocalDateTime.now());
        }
        if ("ACTIVE".equals(livestock.getStatus())) {
            checkZoneCapacity(livestock.getZoneId(), 1);
        }
        livestockMapper.insert(livestock);
        refreshStock(livestock.getZoneId());
    }

    public void update(Livestock livestock) {
        Livestock exist = livestock.getId() == null ? null : livestockMapper.selectById(livestock.getId());
        if (exist == null) {
            throw new BusinessException("畜禽档案不存在");
        }
        checkEarTag(livestock.getEarTag(), livestock.getId());
        if (!Objects.equals(exist.getZoneId(), livestock.getZoneId()) && "ACTIVE".equals(livestock.getStatus())) {
            checkZoneCapacity(livestock.getZoneId(), 1);
        }
        livestockMapper.updateById(livestock);
        if (!Objects.equals(exist.getZoneId(), livestock.getZoneId())) {
            refreshStock(exist.getZoneId());
            refreshStock(livestock.getZoneId());
        }
    }

    public void delete(Long id) {
        Livestock exist = livestockMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException("畜禽档案不存在");
        }
        livestockMapper.deleteById(id);
        refreshStock(exist.getZoneId());
    }

    /**
     * 转栏：变更归属分区并记录变动
     */
    public int transfer(TransferDTO dto) {
        Zone target = zoneMapper.selectById(dto.getTargetZoneId());
        if (target == null) {
            throw new BusinessException("目标分区不存在");
        }
        // 容量校验：转入后存栏不能超过目标分区容量
        int moving = dto.getIds() == null ? 0 : dto.getIds().size();
        if (target.getCapacity() != null) {
            int current = target.getCurrentStock() == null ? 0 : target.getCurrentStock();
            if (current + moving > target.getCapacity()) {
                throw new BusinessException("目标分区容量不足：当前存栏 " + current + "，容量 " + target.getCapacity() + "，最多可再转入 " + Math.max(0, target.getCapacity() - current));
            }
        }
        Set<Long> zoneIds = new HashSet<>();
        int count = 0;
        for (Long id : dto.getIds()) {
            Livestock livestock = livestockMapper.selectById(id);
            if (livestock == null) {
                continue;
            }
            if (!"ACTIVE".equals(livestock.getStatus())) {
                throw new BusinessException("耳标 " + livestock.getEarTag() + " 已不在栏，无法转栏");
            }
            if (Objects.equals(livestock.getZoneId(), dto.getTargetZoneId())) {
                continue;
            }
            LivestockChange change = new LivestockChange();
            change.setLivestockId(livestock.getId());
            change.setEarTag(livestock.getEarTag());
            change.setChangeType("TRANSFER");
            change.setFromZoneId(livestock.getZoneId());
            change.setToZoneId(dto.getTargetZoneId());
            change.setChangeTime(LocalDateTime.now());
            change.setReason(StringUtils.hasText(dto.getReason()) ? dto.getReason() : "转栏");
            change.setOperator(StringUtils.hasText(dto.getOperator()) ? dto.getOperator() : "管理员");
            changeMapper.insert(change);

            zoneIds.add(livestock.getZoneId());
            livestock.setZoneId(dto.getTargetZoneId());
            livestockMapper.updateById(livestock);
            count++;
        }
        zoneIds.forEach(this::refreshStock);
        refreshStock(dto.getTargetZoneId());
        return count;
    }

    /**
     * 出栏 / 死亡登记
     */
    public int changeStatus(StatusChangeDTO dto, String type) {
        String reason = StringUtils.hasText(dto.getReason()) ? dto.getReason() : ("EXIT".equals(type) ? "出栏" : "死亡");
        String status = "EXIT".equals(type) ? "EXIT" : "DEATH";
        Set<Long> zoneIds = new HashSet<>();
        int count = 0;
        for (Long id : dto.getIds()) {
            Livestock livestock = livestockMapper.selectById(id);
            if (livestock == null || !"ACTIVE".equals(livestock.getStatus())) {
                continue;
            }
            LivestockChange change = new LivestockChange();
            change.setLivestockId(livestock.getId());
            change.setEarTag(livestock.getEarTag());
            change.setChangeType(type);
            change.setFromZoneId(livestock.getZoneId());
            change.setChangeTime(LocalDateTime.now());
            change.setReason(reason);
            change.setOperator(StringUtils.hasText(dto.getOperator()) ? dto.getOperator() : "管理员");
            changeMapper.insert(change);

            zoneIds.add(livestock.getZoneId());
            livestock.setStatus(status);
            livestockMapper.updateById(livestock);
            count++;
        }
        zoneIds.forEach(this::refreshStock);
        return count;
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    /**
     * 入栏容量校验：目标分区当前存栏 + 新增数量不能超过容量
     */
    private void checkZoneCapacity(Long zoneId, int add) {
        if (zoneId == null || add <= 0) {
            return;
        }
        Zone zone = zoneMapper.selectById(zoneId);
        if (zone == null || zone.getCapacity() == null) {
            return;
        }
        int current = zone.getCurrentStock() == null ? 0 : zone.getCurrentStock();
        if (current + add > zone.getCapacity()) {
            throw new BusinessException("分区 " + zone.getZoneNo() + " 容量不足：当前存栏 " + current
                    + "，容量 " + zone.getCapacity() + "，最多可再放入 " + Math.max(0, zone.getCapacity() - current));
        }
    }

    public List<Map<String, Object>> history(Long livestockId) {
        Livestock livestock = livestockMapper.selectById(livestockId);
        List<Map<String, Object>> events = new ArrayList<>();
        // 入栏事件
        if (livestock != null && livestock.getEntryTime() != null) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("eventType", "ENTRY");
            entry.put("time", livestock.getEntryTime());
            entry.put("title", "入栏");
            entry.put("desc", "批次 " + nvl(livestock.getBatchNo()) + " · 品种 " + nvl(livestock.getVariety()));
            entry.put("operator", "入栏登记");
            events.add(entry);
        }
        // 转栏 / 出栏 / 死亡 变动事件
        List<LivestockChange> changes = changeMapper.selectList(new LambdaQueryWrapper<LivestockChange>()
                .eq(LivestockChange::getLivestockId, livestockId));
        for (LivestockChange c : changes) {
            Map<String, Object> ev = new LinkedHashMap<>();
            ev.put("eventType", c.getChangeType());
            ev.put("time", c.getChangeTime());
            String title = "TRANSFER".equals(c.getChangeType()) ? "转栏"
                    : "EXIT".equals(c.getChangeType()) ? "出栏"
                    : "DEATH".equals(c.getChangeType()) ? "死亡" : c.getChangeType();
            ev.put("title", title);
            ev.put("desc", c.getReason());
            ev.put("operator", c.getOperator());
            events.add(ev);
        }
        // 关联疫病上报事件
        List<DiseaseReport> diseases = diseaseReportMapper.selectList(new LambdaQueryWrapper<DiseaseReport>()
                .eq(DiseaseReport::getLivestockId, livestockId));
        for (DiseaseReport d : diseases) {
            Map<String, Object> ev = new LinkedHashMap<>();
            ev.put("eventType", "DISEASE");
            ev.put("time", d.getReportTime());
            ev.put("title", "疫病上报");
            ev.put("desc", nvl(d.getSymptoms()) + (StringUtils.hasText(d.getStatus()) ? "（状态：" + d.getStatus() + "）" : ""));
            ev.put("operator", d.getReporter());
            ev.put("status", d.getStatus());
            events.add(ev);
        }
        events.sort(Comparator.comparing((Map<String, Object> e) -> (LocalDateTime) e.get("time"),
                Comparator.nullsLast(Comparator.reverseOrder())));
        return events;
    }

    /**
     * Excel 批量导入
     */
    public Map<String, Object> importExcel(MultipartFile file) {
        List<LivestockImportDTO> rows;
        try {
            rows = EasyExcel.read(file.getInputStream()).head(LivestockImportDTO.class).sheet().doReadSync();
        } catch (Exception e) {
            throw new BusinessException("文件解析失败，请使用系统提供的模板");
        }
        int success = 0;
        List<String> errors = new ArrayList<>();
        Set<String> fileEarTags = new HashSet<>();
        Set<Long> zoneIds = new HashSet<>();
        Map<Long, Integer> pendingAdds = new HashMap<>();

        for (int i = 0; i < rows.size(); i++) {
            LivestockImportDTO row = rows.get(i);
            int lineNo = i + 2;
            try {
                if (!StringUtils.hasText(row.getEarTag())) {
                    throw new BusinessException("耳标不能为空");
                }
                String earTag = row.getEarTag().trim();
                if (!fileEarTags.add(earTag)) {
                    throw new BusinessException("文件内耳标重复");
                }
                if (existsEarTag(earTag, null)) {
                    throw new BusinessException("耳标已存在");
                }
                Livestock livestock = new Livestock();
                livestock.setEarTag(earTag);
                livestock.setBatchNo(row.getBatchNo());
                livestock.setBreed(row.getBreed());
                livestock.setGender(row.getGender());
                livestock.setBirthDate(parseDate(row.getBirthDate()));
                livestock.setEntryTime(parseDateTime(row.getEntryTime()));
                livestock.setSource(row.getSource());
                livestock.setWeight(row.getWeight());
                livestock.setRemark(row.getRemark());
                livestock.setStatus("ACTIVE");
                if (livestock.getEntryTime() == null) {
                    livestock.setEntryTime(LocalDateTime.now());
                }
                if (StringUtils.hasText(row.getZoneNo())) {
                    Zone zone = zoneMapper.selectList(new LambdaQueryWrapper<Zone>()
                                    .eq(Zone::getZoneNo, row.getZoneNo().trim())
                                    .last("limit 1"))
                            .stream().findFirst().orElse(null);
                    if (zone == null) {
                        throw new BusinessException("分区编号不存在：" + row.getZoneNo());
                    }
                    livestock.setZoneId(zone.getId());
                    zoneIds.add(zone.getId());
                    int already = pendingAdds.getOrDefault(zone.getId(), 0);
                    checkZoneCapacity(zone.getId(), already + 1);
                    pendingAdds.put(zone.getId(), already + 1);
                }
                livestockMapper.insert(livestock);
                success++;
            } catch (BusinessException e) {
                errors.add("第" + lineNo + "行：" + e.getMessage());
            } catch (Exception e) {
                errors.add("第" + lineNo + "行：数据格式错误");
            }
        }
        zoneIds.forEach(this::refreshStock);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", rows.size());
        result.put("success", success);
        result.put("fail", rows.size() - success);
        result.put("errors", errors.size() > 20 ? errors.subList(0, 20) : errors);
        return result;
    }

    public void exportExcel(HttpServletResponse response) {
        List<Livestock> list = livestockMapper.selectList(new LambdaQueryWrapper<Livestock>()
                .orderByAsc(Livestock::getEarTag));
        Map<Long, Zone> zoneMap = zoneMapper.selectList(null).stream()
                .collect(Collectors.toMap(Zone::getId, z -> z, (a, b) -> a));
        Map<Long, Barn> barnMap = barnMapper.selectList(null).stream()
                .collect(Collectors.toMap(Barn::getId, b -> b, (a, b) -> a));

        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        List<LivestockExportDTO> data = new ArrayList<>();
        for (Livestock l : list) {
            fillAge(l);
            LivestockExportDTO dto = new LivestockExportDTO();
            dto.setEarTag(l.getEarTag());
            dto.setBatchNo(l.getBatchNo());
            dto.setBreed(l.getBreed());
            dto.setGender(l.getGender());
            dto.setBirthDate(l.getBirthDate() == null ? "" : l.getBirthDate().format(dateFmt));
            dto.setAgeDays(l.getAgeDays());
            dto.setEntryTime(l.getEntryTime() == null ? "" : l.getEntryTime().format(timeFmt));
            dto.setSource(l.getSource());
            dto.setWeight(l.getWeight());
            dto.setStatus(statusText(l.getStatus()));
            dto.setRemark(l.getRemark());
            Zone zone = l.getZoneId() == null ? null : zoneMap.get(l.getZoneId());
            if (zone != null) {
                dto.setZoneNo(zone.getZoneNo());
                Barn barn = barnMap.get(zone.getBarnId());
                dto.setBarnName(barn == null ? "" : barn.getName());
            }
            data.add(dto);
        }
        writeExcel(response, LivestockExportDTO.class, "畜禽档案", "畜禽档案.xlsx", data);
    }

    public void downloadTemplate(HttpServletResponse response) {
        LivestockImportDTO sample = new LivestockImportDTO();
        sample.setEarTag("KM-2026-1001");
        sample.setBatchNo("BATCH-20261201");
        sample.setBreed("大白猪");
        sample.setGender("母");
        sample.setBirthDate("2026-06-01");
        sample.setEntryTime("2026-12-01 09:00:00");
        sample.setSource("基地自繁");
        sample.setZoneNo("Z-A01");
        sample.setWeight(new BigDecimal("95.5"));
        sample.setRemark("示例行，导入前请删除");
        writeExcel(response, LivestockImportDTO.class, "畜禽档案导入", "畜禽档案导入模板.xlsx",
                Collections.singletonList(sample));
    }

    private void writeExcel(HttpServletResponse response, Class<?> head, String sheetName,
                            String fileName, List<?> data) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()).replace("+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encoded);
            EasyExcel.write(response.getOutputStream(), head).sheet(sheetName).doWrite(data);
        } catch (IOException e) {
            throw new BusinessException("文件导出失败");
        }
    }

    private void checkEarTag(String earTag, Long excludeId) {
        if (existsEarTag(earTag, excludeId)) {
            throw new BusinessException("耳标已存在");
        }
    }

    private boolean existsEarTag(String earTag, Long excludeId) {
        return livestockMapper.selectCount(new LambdaQueryWrapper<Livestock>()
                .eq(Livestock::getEarTag, earTag)
                .ne(excludeId != null, Livestock::getId, excludeId)) > 0;
    }

    private void refreshStock(Long zoneId) {
        if (zoneId != null) {
            zoneMapper.refreshStock(zoneId);
        }
    }

    private void fillAge(Livestock livestock) {
        if (livestock.getBirthDate() != null) {
            livestock.setAgeDays((int) ChronoUnit.DAYS.between(livestock.getBirthDate(), LocalDate.now()));
        }
    }

    private LocalDate parseDate(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String text = value.trim();
        if (text.contains(" ")) {
            text = text.substring(0, text.indexOf(' '));
        }
        for (DateTimeFormatter fmt : DATE_FORMATS) {
            try {
                return LocalDate.parse(text, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    private LocalDateTime parseDateTime(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String text = value.trim();
        for (DateTimeFormatter fmt : DATE_TIME_FORMATS) {
            try {
                return LocalDateTime.parse(text, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        LocalDate date = parseDate(text);
        return date == null ? null : date.atStartOfDay();
    }

    private String statusText(String status) {
        if ("ACTIVE".equals(status)) {
            return "在栏";
        }
        if ("EXIT".equals(status)) {
            return "已出栏";
        }
        if ("DEATH".equals(status)) {
            return "死亡";
        }
        return status;
    }
}
