package com.teamproject.monitor.support;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 种养品种与配套传感器字典。
 * 覆盖 3 大类（畜禽养殖 / 水产养殖 / 设施种植）共 18 个品种。
 */
public final class FarmCatalog {

    public static final String LIVESTOCK = "LIVESTOCK";
    public static final String AQUACULTURE = "AQUACULTURE";
    public static final String PLANTING = "PLANTING";

    public static final Map<String, String> CATEGORY_NAMES = new LinkedHashMap<>();

    static {
        CATEGORY_NAMES.put(LIVESTOCK, "畜禽养殖");
        CATEGORY_NAMES.put(AQUACULTURE, "水产养殖");
        CATEGORY_NAMES.put(PLANTING, "设施种植");
    }

    /** 传感器定义：编码、名称、单位与适宜区间。 */
    public static class SensorDef {
        public final String code;
        public final String name;
        public final String unit;
        public final double idealMin;
        public final double idealMax;

        SensorDef(String code, String name, String unit, double idealMin, double idealMax) {
            this.code = code;
            this.name = name;
            this.unit = unit;
            this.idealMin = idealMin;
            this.idealMax = idealMax;
        }
    }

    /** 种养品种定义。 */
    public static class Species {
        public final String code;
        public final String name;
        public final String category;
        public final double baseA;
        public final double baseB;

        Species(String code, String name, String category, double baseA, double baseB) {
            this.code = code;
            this.name = name;
            this.category = category;
            this.baseA = baseA;
            this.baseB = baseB;
        }
    }

    public static final Map<String, SensorDef> SENSORS = new LinkedHashMap<>();

    static {
        addSensor("airTemp", "空气温度", "℃", 18, 30);
        addSensor("airHumidity", "空气湿度", "%", 40, 80);
        addSensor("ammonia", "氨气", "ppm", 0, 25);
        addSensor("co2", "二氧化碳", "ppm", 400, 1500);
        addSensor("h2s", "硫化氢", "ppm", 0, 10);
        addSensor("light", "光照", "lx", 0, 60000);
        addSensor("dust", "粉尘", "mg/m³", 0, 5);

        addSensor("waterTemp", "水温", "℃", 18, 30);
        addSensor("dissolvedOxygen", "溶解氧", "mg/L", 4, 12);
        addSensor("ph", "pH", "", 6.5, 9);
        addSensor("ammoniaNitrogen", "氨氮", "mg/L", 0, 0.5);
        addSensor("nitrite", "亚硝酸盐", "mg/L", 0, 0.2);
        addSensor("turbidity", "浊度", "NTU", 0, 30);
        addSensor("salinity", "盐度", "‰", 0, 35);

        addSensor("soilTemp", "土壤温度", "℃", 15, 30);
        addSensor("soilMoisture", "土壤水分", "%", 50, 85);
        addSensor("soilPh", "土壤pH", "", 5.5, 7.5);
        addSensor("ec", "EC电导率", "mS/cm", 0.5, 3);
    }

    public static final List<Species> SPECIES = new ArrayList<>();

    static {
        addSpecies("PIG", "生猪", LIVESTOCK, 27.5, 66);
        addSpecies("BROILER", "肉鸡", LIVESTOCK, 26.0, 62);
        addSpecies("LAYER", "蛋鸡", LIVESTOCK, 24.0, 60);
        addSpecies("BEEF_CATTLE", "肉牛", LIVESTOCK, 22.0, 65);
        addSpecies("SHEEP", "肉羊", LIVESTOCK, 21.0, 60);
        addSpecies("RABBIT", "肉兔", LIVESTOCK, 20.0, 62);

        addSpecies("GRASS_CARP", "草鱼", AQUACULTURE, 24.0, 5.2);
        addSpecies("SEA_BASS", "鲈鱼", AQUACULTURE, 23.0, 5.5);
        addSpecies("WHITE_SHRIMP", "南美白对虾", AQUACULTURE, 26.0, 5.0);
        addSpecies("CRUCIAN", "鲫鱼", AQUACULTURE, 23.0, 5.3);
        addSpecies("YELLOW_CATFISH", "黄颡鱼", AQUACULTURE, 24.0, 5.1);
        addSpecies("CRAB", "中华绒螯蟹", AQUACULTURE, 23.0, 5.4);

        addSpecies("TOMATO", "番茄", PLANTING, 22.0, 68);
        addSpecies("CUCUMBER", "黄瓜", PLANTING, 21.0, 72);
        addSpecies("LETTUCE", "生菜", PLANTING, 18.0, 70);
        addSpecies("OYSTER_MUSHROOM", "平菇", PLANTING, 20.0, 65);
        addSpecies("STRAWBERRY", "草莓", PLANTING, 19.0, 66);
        addSpecies("PEPPER", "辣椒", PLANTING, 23.0, 64);
    }

    private FarmCatalog() {
    }

    private static void addSensor(String code, String name, String unit, double min, double max) {
        SENSORS.put(code, new SensorDef(code, name, unit, min, max));
    }

    private static void addSpecies(String code, String name, String category, double baseA, double baseB) {
        SPECIES.add(new Species(code, name, category, baseA, baseB));
    }

    public static String categoryName(String category) {
        return CATEGORY_NAMES.getOrDefault(category, "未知分类");
    }

    public static Species species(String code) {
        for (Species item : SPECIES) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static List<Species> byCategory(String category) {
        List<Species> result = new ArrayList<>();
        for (Species item : SPECIES) {
            if (item.category.equals(category)) {
                result.add(item);
            }
        }
        return result;
    }

    public static List<String> sensorCodesOf(String category) {
        return switch (category == null ? "" : category) {
            case AQUACULTURE -> List.of("waterTemp", "dissolvedOxygen", "ph", "ammoniaNitrogen",
                    "nitrite", "turbidity", "salinity");
            case PLANTING -> List.of("airTemp", "airHumidity", "soilTemp", "soilMoisture", "light",
                    "co2", "soilPh", "ec");
            default -> List.of("airTemp", "airHumidity", "ammonia", "co2", "h2s", "light", "dust");
        };
    }

    public static String primaryName(String category) {
        return switch (category == null ? "" : category) {
            case AQUACULTURE -> "水温";
            case PLANTING -> "土壤温度";
            default -> "空气温度";
        };
    }

    public static String primaryUnit(String category) {
        return "℃";
    }

    public static String secondaryName(String category) {
        return switch (category == null ? "" : category) {
            case AQUACULTURE -> "溶解氧";
            case PLANTING -> "土壤水分";
            default -> "空气湿度";
        };
    }

    public static String secondaryUnit(String category) {
        return AQUACULTURE.equals(category) ? "mg/L" : "%";
    }

    /** 传感器初值：主指标取品种基准值，其余按品种给合理默认值。 */
    public static double defaultValue(Species species, String code) {
        boolean shrimpOrCrab = "WHITE_SHRIMP".equals(species.code) || "CRAB".equals(species.code);
        return switch (code) {
            case "airTemp", "waterTemp", "soilTemp" -> species.baseA;
            case "airHumidity", "dissolvedOxygen", "soilMoisture" -> species.baseB;
            case "ammonia" -> 8 + Math.abs(species.code.hashCode() % 6);
            case "co2" -> 650 + Math.abs(species.code.hashCode() % 200);
            case "h2s" -> 1.5 + Math.abs(species.code.hashCode() % 3) * 0.4;
            case "light" -> PLANTING.equals(species.category) ? 26000 : 320;
            case "dust" -> 1.1 + Math.abs(species.code.hashCode() % 4) * 0.2;
            case "ph" -> 7.3 + Math.abs(species.code.hashCode() % 3) * 0.1;
            case "ammoniaNitrogen" -> 0.12 + Math.abs(species.code.hashCode() % 4) * 0.02;
            case "nitrite" -> 0.04 + Math.abs(species.code.hashCode() % 3) * 0.01;
            case "turbidity" -> 10 + Math.abs(species.code.hashCode() % 8);
            case "salinity" -> shrimpOrCrab ? 24.0 : 0.3;
            case "soilPh" -> 6.2 + Math.abs(species.code.hashCode() % 4) * 0.15;
            case "ec" -> 1.2 + Math.abs(species.code.hashCode() % 5) * 0.2;
            default -> 0;
        };
    }

    public static String sensorName(String code) {
        SensorDef def = SENSORS.get(code);
        return def == null ? code : def.name;
    }

    public static String sensorUnit(String code) {
        SensorDef def = SENSORS.get(code);
        return def == null ? "" : def.unit;
    }

    /** 依据适宜区间计算传感器状态。 */
    public static String sensorStatus(String code, double value) {
        SensorDef def = SENSORS.get(code);
        if (def == null) {
            return "NORMAL";
        }
        double span = Math.max(0.001, def.idealMax - def.idealMin);
        if (value < def.idealMin - span * 0.25 || value > def.idealMax + span * 0.25) {
            return "ALARM";
        }
        if (value < def.idealMin || value > def.idealMax) {
            return "WARNING";
        }
        return "NORMAL";
    }

    public static String statusName(String status) {
        return switch (status == null ? "" : status) {
            case "WARNING" -> "关注";
            case "ALARM" -> "异常";
            default -> "正常";
        };
    }

    public static List<Map<String, Object>> categoryOptions() {
        List<Map<String, Object>> result = new ArrayList<>();
        CATEGORY_NAMES.forEach((value, label) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("value", value);
            item.put("label", label);
            List<Map<String, Object>> species = new ArrayList<>();
            for (Species sp : byCategory(value)) {
                Map<String, Object> spItem = new LinkedHashMap<>();
                spItem.put("value", sp.code);
                spItem.put("label", sp.name);
                spItem.put("category", sp.category);
                species.add(spItem);
            }
            item.put("species", species);
            result.add(item);
        });
        return result;
    }

    public static List<Map<String, Object>> sensorOptions() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (SensorDef def : SENSORS.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("value", def.code);
            item.put("label", def.name);
            item.put("unit", def.unit);
            result.add(item);
        }
        return result;
    }
}
