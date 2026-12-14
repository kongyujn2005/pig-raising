package com.smartfarm.warning.common;

/**
 * 告警等级工具
 */
public final class AlarmLevelUtil {

    private AlarmLevelUtil() {
    }

    public static String name(Integer level) {
        if (level == null) {
            return "未知";
        }
        switch (level) {
            case 1:
                return "一般";
            case 2:
                return "较重";
            case 3:
                return "严重";
            case 4:
                return "紧急";
            default:
                return "未知";
        }
    }

    /**
     * 按等级给出处置时限（小时）
     */
    public static long handleHours(Integer level) {
        if (level == null) {
            return 24;
        }
        switch (level) {
            case 4:
                return 2;
            case 3:
                return 6;
            case 2:
                return 24;
            default:
                return 48;
        }
    }
}
