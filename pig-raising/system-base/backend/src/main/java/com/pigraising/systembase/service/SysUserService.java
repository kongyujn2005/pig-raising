package com.pigraising.systembase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pigraising.systembase.dto.PageResult;
import com.pigraising.systembase.dto.UserSaveRequest;
import com.pigraising.systembase.entity.SysRole;
import com.pigraising.systembase.entity.SysUser;
import com.pigraising.systembase.mapper.SysRoleMapper;
import com.pigraising.systembase.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户查询、增删改与状态 / 密码维护
 */
@Service
@RequiredArgsConstructor
public class SysUserService {

    public static final int STATUS_ENABLED = 1;
    public static final int STATUS_DISABLED = 0;

    /** 新增用户与重置密码时使用的默认密码 */
    public static final String DEFAULT_PASSWORD = "Pig@2026";

    /** 分页时单页最大条数 */
    private static final long MAX_PAGE_SIZE = 200;

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;

    /**
     * 用户分页查询：关键字匹配账号 / 姓名 / 手机号
     */
    public PageResult<SysUser> page(String keyword, Long roleId, Integer status, long pageNum, long pageSize) {
        long current = pageNum < 1 ? 1 : pageNum;
        long size = pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);

        LambdaQueryWrapper<SysUser> wrapper = Wrappers.<SysUser>lambdaQuery()
                .and(StringUtils.hasText(keyword), query -> query
                        .like(SysUser::getUsername, keyword)
                        .or().like(SysUser::getRealName, keyword)
                        .or().like(SysUser::getPhone, keyword))
                .eq(roleId != null, SysUser::getRoleId, roleId)
                .eq(status != null, SysUser::getStatus, status)
                .orderByDesc(SysUser::getStatus)
                .orderByAsc(SysUser::getId);

        Page<SysUser> page = sysUserMapper.selectPage(new Page<>(current, size), wrapper);
        fillRoleName(page.getRecords());
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    public SysUser findById(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user != null) {
            fillRoleName(Collections.singletonList(user));
        }
        return user;
    }

    /**
     * 账号是否已被占用，excludeId 用于编辑时排除自身
     */
    public boolean usernameExists(String username, Long excludeId) {
        return sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username)
                .ne(excludeId != null, SysUser::getId, excludeId)) > 0;
    }

    /**
     * 新增用户：未指定密码时使用默认密码，未指定状态时默认启用
     */
    public SysUser create(UserSaveRequest request) {
        LocalDateTime now = LocalDateTime.now();
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(StringUtils.hasText(request.getPassword()) ? request.getPassword() : DEFAULT_PASSWORD);
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setRoleId(request.getRoleId());
        user.setStatus(request.getStatus() == null ? STATUS_ENABLED : request.getStatus());
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        sysUserMapper.insert(user);
        fillRoleName(Collections.singletonList(user));
        return user;
    }

    /**
     * 编辑用户：账号不允许修改
     *
     * @return 更新后的用户，用户不存在返回 null
     */
    public SysUser update(Long id, UserSaveRequest request) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            return null;
        }
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setRoleId(request.getRoleId());
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(request.getPassword());
        }
        user.setUpdatedAt(LocalDateTime.now());
        sysUserMapper.updateById(user);
        fillRoleName(Collections.singletonList(user));
        return user;
    }

    public boolean delete(Long id) {
        return sysUserMapper.deleteById(id) > 0;
    }

    /**
     * 启用 / 停用用户
     *
     * @return 更新后的用户，用户不存在返回 null
     */
    public SysUser updateStatus(Long id, Integer status) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            return null;
        }
        user.setStatus(status != null ? status : (STATUS_ENABLED == user.getStatus() ? STATUS_DISABLED : STATUS_ENABLED));
        user.setUpdatedAt(LocalDateTime.now());
        sysUserMapper.updateById(user);
        fillRoleName(Collections.singletonList(user));
        return user;
    }

    /**
     * 重置密码为默认密码
     *
     * @return 新密码，用户不存在返回 null
     */
    public String resetPassword(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            return null;
        }
        user.setPassword(DEFAULT_PASSWORD);
        user.setUpdatedAt(LocalDateTime.now());
        sysUserMapper.updateById(user);
        return DEFAULT_PASSWORD;
    }

    /**
     * 按 role_id 补充角色名称，避免前端再查一次角色表
     */
    private void fillRoleName(List<SysUser> users) {
        if (users == null || users.isEmpty()) {
            return;
        }
        Map<Long, String> roleNames = sysRoleMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysRole::getId, SysRole::getRoleName, (first, second) -> first));
        users.forEach(user -> user.setRoleName(roleNames.getOrDefault(user.getRoleId(), "未分配")));
    }
}
