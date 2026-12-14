package com.livestock.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class LivestockExportDTO {

    @ExcelProperty("耳标")
    private String earTag;

    @ExcelProperty("批次号")
    private String batchNo;

    @ExcelProperty("品种")
    private String breed;

    @ExcelProperty("性别")
    private String gender;

    @ExcelProperty("出生日期")
    private String birthDate;

    @ExcelProperty("日龄")
    private Integer ageDays;

    @ExcelProperty("入栏时间")
    private String entryTime;

    @ExcelProperty("来源")
    private String source;

    @ExcelProperty("栏舍")
    private String barnName;

    @ExcelProperty("分区编号")
    private String zoneNo;

    @ExcelProperty("体重(kg)")
    private BigDecimal weight;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("备注")
    private String remark;
}
