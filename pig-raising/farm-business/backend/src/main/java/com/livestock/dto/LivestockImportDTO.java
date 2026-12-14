package com.livestock.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class LivestockImportDTO {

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

    @ExcelProperty("入栏时间")
    private String entryTime;

    @ExcelProperty("来源")
    private String source;

    @ExcelProperty("分区编号")
    private String zoneNo;

    @ExcelProperty("体重(kg)")
    private BigDecimal weight;

    @ExcelProperty("备注")
    private String remark;
}
