package com.pigraising.systembase.controller;

import com.pigraising.systembase.common.Result;
import com.pigraising.systembase.dto.RoleSaveRequest;
import com.pigraising.systembase.dto.StatusRequest;
import com.pigraising.systembase.entity.SysRole;
import com.pigraising.systembase.service.SysRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 角色定义管理：角色增删改、菜单授权与启停
 */
@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RoleController {

    private final SysRoleService sysRoleService;

    /**
     * 角色列表，菜单权限数由 menu_keys 统计得出
     */
    @GetMapping
    public Result<List<SysRole>> list() {
        return Result.success(sysRoleService.list());
    }

    /**
     * 角色详情
     */
    @GetMapping("/{id}")
    public Result<SysRole> detail(@PathVariable Long id) {
        SysRole role = sysRoleService.findById(id);
        if (role == null) {
            return Result.error(404, "角色不存在：" + id);
        }
        return Result.success(role);
    }

    /**
     * 新增角色，请求体 {"roleCode":"FARM_MGR","roleName":"养殖场长","description":"..."}
     */
    @PostMapping
    public Result<SysRole> create(@Valid @RequestBody RoleSaveRequest request) {
        if (sysRoleService.roleCodeExists(request.getRoleCode(), null)) {
            return Result.error(400, "角色编码已存在：" + request.getRoleCode());
        }
        return Result.success(sysRoleService.create(request));
    }

    /**
     * 编辑角色；传 menuKeys 即覆盖菜单授权（可传空串取消全部授权）
     */
    @PutMapping("/{id}")
    public Result<SysRole> update(@PathVariable Long id, @Valid @RequestBody RoleSaveRequest request) {
        SysRole role = sysRoleService.update(id, request);
        if (role == null) {
            return Result.error(404, "角色不存在：" + id);
        }
        return Result.success(role);
    }

    /**
     * 删除角色
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!sysRoleService.delete(id)) {
            return Result.error(404, "角色不存在：" + id);
        }
        return Result.success(null);
    }

    /**
     * 启用 / 停用角色，请求体 {"status":1}；不传则在两者间切换
     */
    @PutMapping("/{id}/status")
    public Result<SysRole> updateStatus(@PathVariable Long id,
                                        @RequestBody(required = false) StatusRequest request) {
        SysRole role = sysRoleService.updateStatus(id, request == null ? null : request.getStatus());
        if (role == null) {
            return Result.error(404, "角色不存在：" + id);
        }
        return Result.success(role);
    }
}
