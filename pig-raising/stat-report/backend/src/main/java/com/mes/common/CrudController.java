package com.mes.common;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 通用增删改查控制器：各业务模块继承后只需声明表结构差异
 */
public abstract class CrudController<T> {

    protected final BaseMapper<T> mapper;

    protected CrudController(BaseMapper<T> mapper) {
        this.mapper = mapper;
    }

    /** 需要模糊匹配的字段（其余字段等值匹配） */
    protected Set<String> likeFields() {
        return Collections.singleton("name");
    }

    /** 默认排序字段 */
    protected String defaultOrder() {
        return "id";
    }

    @GetMapping("/page")
    public Result<IPage<T>> page(@RequestParam Map<String, Object> params) {
        QueryWrapper<T> wrapper = QueryHelper.wrapper(params, likeFields());
        wrapper.orderByDesc(defaultOrder());
        IPage<T> page = mapper.selectPage(QueryHelper.page(params), wrapper);
        return Result.ok(page);
    }

    @GetMapping("/list")
    public Result<List<T>> list(@RequestParam Map<String, Object> params) {
        QueryWrapper<T> wrapper = QueryHelper.wrapper(params, likeFields());
        wrapper.orderByAsc(defaultOrder());
        return Result.ok(mapper.selectList(wrapper));
    }

    @GetMapping("/{id}")
    public Result<T> info(@PathVariable Long id) {
        return Result.ok(mapper.selectById(id));
    }

    @PostMapping("/save")
    public Result<T> create(@RequestBody T entity) {
        mapper.insert(entity);
        return Result.ok(entity);
    }

    @PutMapping("/update")
    public Result<T> update(@RequestBody T entity) {
        mapper.updateById(entity);
        return Result.ok(entity);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        mapper.deleteById(id);
        return Result.ok();
    }
}
