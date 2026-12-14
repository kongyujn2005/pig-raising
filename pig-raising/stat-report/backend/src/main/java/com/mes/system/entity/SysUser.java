package com.mes.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.mes.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SysUser（表 sys_user）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    /** 登录账号 */
    private String username;

    /** 密码（SHA-256），只允许写入，接口不返回 */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    /** 姓名 */
    private String realName;

    /** 角色 ADMIN/PLANNER/OPERATOR/QC */
    private String role;

    /** 手机号 */
    private String phone;

    /** 1 启用 0 停用 */
    private Integer status;

}
