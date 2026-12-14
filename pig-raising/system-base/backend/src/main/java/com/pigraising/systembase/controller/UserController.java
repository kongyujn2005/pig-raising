package com.pigraising.systembase.controller;

import com.pigraising.systembase.common.Result;
import com.pigraising.systembase.dto.PageResult;
import com.pigraising.systembase.dto.StatusRequest;
import com.pigraising.systembase.dto.UserSaveRequest;
import com.pigraising.systembase.entity.SysUser;
import com.pigraising.systembase.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 人员权限管理：账号查询、增删改、启停与密码重置
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final SysUserService sysUserService;

    /**
     * 用户分页：keyword 匹配账号 / 姓名 / 手机号，roleId 与 status 可选
     */
    @GetMapping
    public Result<PageResult<SysUser>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long roleId,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(sysUserService.page(keyword, roleId, status, pageNum, pageSize));
    }

    /**
     * 用户详情
     */
    @GetMapping("/{id}")
    public Result<SysUser> detail(@PathVariable Long id) {
        SysUser user = sysUserService.findById(id);
        if (user == null) {
            return Result.error(404, "用户不存在：" + id);
        }
        return Result.success(user);
    }

    /**
     * 新增用户，请求体 {"username":"wangjianjun","realName":"王建军","phone":"13800138002","roleId":2}
     */
    @PostMapping
    public Result<SysUser> create(@Valid @RequestBody UserSaveRequest request) {
        if (sysUserService.usernameExists(request.getUsername(), null)) {
            return Result.error(400, "账号已存在：" + request.getUsername());
        }
        return Result.success(sysUserService.create(request));
    }

    /**
     * 编辑用户，账号不可修改
     */
    @PutMapping("/{id}")
    public Result<SysUser> update(@PathVariable Long id, @Valid @RequestBody UserSaveRequest request) {
        SysUser user = sysUserService.update(id, request);
        if (user == null) {
            return Result.error(404, "用户不存在：" + id);
        }
        return Result.success(user);
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!sysUserService.delete(id)) {
            return Result.error(404, "用户不存在：" + id);
        }
        return Result.success(null);
    }

    /**
     * 启用 / 停用用户，请求体 {"status":0}；不传则在两者间切换
     */
    @PutMapping("/{id}/status")
    public Result<SysUser> updateStatus(@PathVariable Long id,
                                        @RequestBody(required = false) StatusRequest request) {
        SysUser user = sysUserService.updateStatus(id, request == null ? null : request.getStatus());
        if (user == null) {
            return Result.error(404, "用户不存在：" + id);
        }
        return Result.success(user);
    }

    /**
     * 重置密码为默认密码，返回新密码供管理员告知本人
     */
    @PutMapping("/{id}/password")
    public Result<String> resetPassword(@PathVariable Long id) {
        String password = sysUserService.resetPassword(id);
        if (password == null) {
            return Result.error(404, "用户不存在：" + id);
        }
        return Result.success("密码已重置", password);
    }
}
