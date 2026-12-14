package com.mes.common;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 单据号生成：前缀 + 日期(8) + 随机序列(4)
 */
public final class NoUtil {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private NoUtil() {
    }

    public static String generate(String prefix) {
        return prefix + LocalDate.now().format(DATE)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    public static String generate(String prefix, String seed) {
        return prefix + LocalDate.now().format(DATE)
                + String.format("%04d", Math.abs(seed.hashCode()) % 10000);
    }
}
