package com.pigraising.systembase.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.systembase.dto.RoleSaveRequest;
import com.pigraising.systembase.entity.SysRole;
import com.pigraising.systembase.mapper.SysRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 角色查询、增删改与菜单授权
 */
@Service
@RequiredArgsConstructor
public class SysRoleService {

    public static final int STATUS_ENABLED = 1;
    public static final int STATUS_DISABLED = 0;

    private final SysRoleMapper sysRoleMapper;

    /**
     * 角色列表：启用在前，并按 id 正序
     */
    public List<SysRole> list() {
        List<SysRole> roles = sysRoleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                .orderByDesc(SysRole::getStatus)
                .orderByAsc(SysRole::getId));
        roles.forEach(this::fillMenuCount);
        return roles;
    }

    public SysRole findById(Long id) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role != null) {
            fillMenuCount(role);
        }
        return role;
    }

    /**
     * 角色编码是否已被占用，excludeId 用于编辑时排除自身
     */
    public boolean roleCodeExists(String roleCode, Long excludeId) {
        return sysRoleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, roleCode)
                .ne(excludeId != null, SysRole::getId, excludeId)) > 0;
    }

    /**
     * 新增角色：默认启用，未传菜单权限时置为空串
     */
    public SysRole create(RoleSaveRequest request) {
        LocalDateTime now = LocalDateTime.now();
        SysRole role = new SysRole();
        role.setRoleCode(request.getRoleCode());
        role.setRoleName(request.getRoleName());
        role.setDescription(request.getDescription());
        role.setMenuKeys(StringUtils.hasText(request.getMenuKeys()) ? request.getMenuKeys() : "");
        role.setStatus(request.getStatus() == null ? STATUS_ENABLED : request.getStatus());
        role.setCreatedAt(now);
        role.setUpdatedAt(now);
        sysRoleMapper.insert(role);
        fillMenuCount(role);
        return role;
    }

    /**
     * 编辑角色：传 menuKeys 即覆盖授权（允许传空串表示取消全部授权）
     *
     * @return 更新后的角色，角色不存在返回 null
     */
    public SysRole update(Long id, RoleSaveRequest request) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            return null;
        }
        role.setRoleName(request.getRoleName());
        role.setDescription(request.getDescription());
        if (request.getMenuKeys() != null) {
            role.setMenuKeys(request.getMenuKeys());
        }
        if (request.getStatus() != null) {
            role.setStatus(request.getStatus());
        }
        role.setUpdatedAt(LocalDateTime.now());
        sysRoleMapper.updateById(role);
        fillMenuCount(role);
        return role;
    }

    public boolean delete(Long id) {
        return sysRoleMapper.deleteById(id) > 0;
    }

    /**
     * 启用 / 停用角色
     *
     * @return 更新后的角色，角色不存在返回 null
     */
    public SysRole updateStatus(Long id, Integer status) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            return null;
        }
        role.setStatus(status != null ? status : (STATUS_ENABLED == role.getStatus() ? STATUS_DISABLED : STATUS_ENABLED));
        role.setUpdatedAt(LocalDateTime.now());
        sysRoleMapper.updateById(role);
        fillMenuCount(role);
        return role;
    }

    private void fillMenuCount(SysRole role) {
        role.setMenuCount(menuCountOf(role.getMenuKeys()));
    }

    /**
     * 统计逗号分隔的菜单权限项数
     */
    private int menuCountOf(String menuKeys) {
        if (!StringUtils.hasText(menuKeys)) {
            return 0;
        }
        return (int) Arrays.stream(menuKeys.split(","))
                .filter(StringUtils::hasText)
                .count();
    }
}
