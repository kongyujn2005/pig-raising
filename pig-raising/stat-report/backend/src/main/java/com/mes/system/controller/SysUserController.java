package com.mes.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mes.common.AuthContext;
import com.mes.common.BizException;
import com.mes.common.CrudController;
import com.mes.common.Result;
import com.mes.system.entity.SysUser;
import com.mes.system.mapper.SysUserMapper;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Set;

/**
 * 用户管理
 */
@RestController
@RequestMapping("/user")
public class SysUserController extends CrudController<SysUser> {

    private final SysUserMapper userMapper;

    public SysUserController(SysUserMapper mapper) {
        super(mapper);
        this.userMapper = mapper;
    }

    @Override
    protected Set<String> likeFields() {
        return Collections.singleton("realName");
    }

    @Override
    @PostMapping("/save")
    public Result<SysUser> create(@RequestBody SysUser entity) {
        AuthContext.require("ADMIN");
        Long exists = userMapper.selectCount(new QueryWrapper<SysUser>().eq("username", entity.getUsername()));
        if (exists != null && exists > 0) {
            throw new BizException("账号已存在");
        }
        String raw = entity.getPassword() == null || entity.getPassword().isEmpty()
                ? "123456" : entity.getPassword();
        entity.setPassword(AuthController.sha256(raw));
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        userMapper.insert(entity);
        return Result.ok(entity);
    }

    @Override
    @PutMapping("/update")
    public Result<SysUser> update(@RequestBody SysUser entity) {
        AuthContext.require("ADMIN");
        if (entity.getId() == null) {
            throw new BizException("缺少用户 ID");
        }
        if (entity.getPassword() != null && !entity.getPassword().isEmpty()) {
            entity.setPassword(AuthController.sha256(entity.getPassword()));
        } else {
            entity.setPassword(null);
        }
        userMapper.updateById(entity);
        return Result.ok(entity);
    }

    /** 重置密码为 123456 */
    @PostMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        AuthContext.require("ADMIN");
        SysUser user = new SysUser();
        user.setId(id);
        user.setPassword(AuthController.sha256("123456"));
        userMapper.updateById(user);
        return Result.ok();
    }
}
