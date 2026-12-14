package com.pigraising.systembase.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 角色新增 / 编辑入参
 */
@Data
public class RoleSaveRequest {

    /** 角色编码，如 FARM_MGR，新增后不允许修改 */
    @NotBlank(message = "角色编码不能为空")
    private String roleCode;

    @NotBlank(message = "角色名称不能为空")
    private String roleName;

    /** 角色说明 */
    private String description;

    /** 菜单权限标识，多个用逗号分隔；为空表示不授权 */
    private String menuKeys;

    /** 状态：1 启用 0 停用，缺省启用 */
    private Integer status;
}
