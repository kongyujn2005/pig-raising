package com.mes.common;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 把前端传来的查询参数转换成 QueryWrapper：
 * 分页参数 page/size 之外的字段一律作为等值过滤条件，likeFields 中的字段使用模糊匹配。
 */
public final class QueryHelper {

    private static final Pattern NUMBER = Pattern.compile("^-?\\d+$");
    private static final Pattern PAGE_KEYS = Pattern.compile("^(page|size|current|orderBy|asc)$");

    private QueryHelper() {
    }

    public static <T> Page<T> page(Map<String, Object> params) {
        long current = parseLong(params.get("page"), 1);
        long size = parseLong(params.get("size"), 10);
        if (size > 200) {
            size = 200;
        }
        return new Page<>(current, size);
    }

    public static <T> QueryWrapper<T> wrapper(Map<String, Object> params, Set<String> likeFields) {
        QueryWrapper<T> wrapper = new QueryWrapper<>();
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            String key = entry.getKey();
            Object raw = entry.getValue();
            if (PAGE_KEYS.matcher(key).matches() || raw == null) {
                continue;
            }
            String value = String.valueOf(raw).trim();
            if (value.isEmpty() || "null".equalsIgnoreCase(value)) {
                continue;
            }
            String column = camelToUnderline(key);
            if (likeFields.contains(key)) {
                wrapper.like(column, value);
            } else if (NUMBER.matcher(value).matches()) {
                wrapper.eq(column, Long.valueOf(value));
            } else {
                wrapper.eq(column, value);
            }
        }
        return wrapper;
    }

    public static String camelToUnderline(String name) {
        StringBuilder sb = new StringBuilder(name.length() + 4);
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    sb.append('_');
                }
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static long parseLong(Object value, long defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            long v = Long.parseLong(String.valueOf(value));
            return v < 1 ? defaultValue : v;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
