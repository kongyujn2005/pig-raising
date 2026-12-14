package com.livestock.controller;

import com.livestock.common.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 品类字典：三大分类 × 养殖/种植品种 × 配套传感器
 */
@RestController
@RequestMapping("/api/dict")
public class DictController {

    @GetMapping("/categories")
    public R<List<Map<String, Object>>> categories() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(category("LIVESTOCK", "畜禽养殖",
                Arrays.asList("猪", "鸡", "牛", "羊", "兔"),
                Arrays.asList("空气温度", "空气湿度", "氨气", "二氧化碳", "硫化氢", "光照", "粉尘")));
        list.add(category("AQUATIC", "水产养殖",
                Arrays.asList("草鱼", "鲈鱼", "南美白对虾", "鲫鱼", "黄颡鱼", "中华绒螯蟹"),
                Arrays.asList("水温", "溶解氧", "pH", "氨氮", "亚硝酸盐", "浊度", "盐度")));
        list.add(category("GREENHOUSE", "设施种植",
                Arrays.asList("番茄", "黄瓜", "生菜", "平菇", "草莓", "辣椒"),
                Arrays.asList("空气温度", "空气湿度", "土壤温度", "土壤水分", "光照", "二氧化碳", "土壤 pH", "EC 电导率")));
        return R.ok(list);
    }

    private Map<String, Object> category(String code, String name, List<String> varieties, List<String> sensors) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("name", name);
        map.put("varieties", varieties);
        map.put("sensors", sensors);
        return map;
    }
}
