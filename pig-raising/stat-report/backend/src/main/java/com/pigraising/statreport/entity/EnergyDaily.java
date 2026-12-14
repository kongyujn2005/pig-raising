package com.pigraising.statreport.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 能耗日汇总（对应表 stat_energy_daily）。
 *
 * 三种分类的能耗分项不同：畜禽为通风/降温/供暖/照明，水产为增氧/水泵/投饵/照明，
 * 种植为卷帘/补光/加温/灌溉。为保持表结构统一，统一用 item1~item4 四个字段承载，
 * 分项名称由前端按分类映射（见 stat-report/frontend/src/mock/data.js 的 ENERGY_ITEMS）。
 */
@TableName("stat_energy_daily")
public class EnergyDaily {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 统计日期 */
    private LocalDate statDate;

    /** 分类：livestock 畜禽 / aquatic 水产 / planting 种植 */
    private String category;

    /** 监测单元编号与名称，如 L01 / 一号育肥猪舍 */
    private String unitCode;
    private String unitName;

    /** 品种，如 生猪、南美白对虾、番茄 */
    private String species;

    /** 四项分能耗（kWh） */
    private BigDecimal item1;
    private BigDecimal item2;
    private BigDecimal item3;
    private BigDecimal item4;

    /** 合计用电（kWh） */
    private BigDecimal electricKwh;

    /** 用水量（m³） */
    private BigDecimal waterM3;

    /** 折算费用（元），电 0.68 元/kWh、水 4.20 元/m³ */
    private BigDecimal costYuan;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getStatDate() {
        return statDate;
    }

    public void setStatDate(LocalDate statDate) {
        this.statDate = statDate;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getUnitCode() {
        return unitCode;
    }

    public void setUnitCode(String unitCode) {
        this.unitCode = unitCode;
    }

    public String getUnitName() {
        return unitName;
    }

    public void setUnitName(String unitName) {
        this.unitName = unitName;
    }

    public String getSpecies() {
        return species;
    }

    public void setSpecies(String species) {
        this.species = species;
    }

    public BigDecimal getItem1() {
        return item1;
    }

    public void setItem1(BigDecimal item1) {
        this.item1 = item1;
    }

    public BigDecimal getItem2() {
        return item2;
    }

    public void setItem2(BigDecimal item2) {
        this.item2 = item2;
    }

    public BigDecimal getItem3() {
        return item3;
    }

    public void setItem3(BigDecimal item3) {
        this.item3 = item3;
    }

    public BigDecimal getItem4() {
        return item4;
    }

    public void setItem4(BigDecimal item4) {
        this.item4 = item4;
    }

    public BigDecimal getElectricKwh() {
        return electricKwh;
    }

    public void setElectricKwh(BigDecimal electricKwh) {
        this.electricKwh = electricKwh;
    }

    public BigDecimal getWaterM3() {
        return waterM3;
    }

    public void setWaterM3(BigDecimal waterM3) {
        this.waterM3 = waterM3;
    }

    public BigDecimal getCostYuan() {
        return costYuan;
    }

    public void setCostYuan(BigDecimal costYuan) {
        this.costYuan = costYuan;
    }
}
