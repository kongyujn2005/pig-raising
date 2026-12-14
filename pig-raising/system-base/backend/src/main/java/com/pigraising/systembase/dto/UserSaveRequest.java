package com.pigraising.systembase.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

/**
 * 用户新增 / 编辑入参
 */
@Data
public class UserSaveRequest {

    /** 登录账号，新增后不允许修改 */
    @NotBlank(message = "账号不能为空")
    private String username;

    /** 初始密码，留空时使用默认密码 */
    private String password;

    @NotBlank(message = "姓名不能为空")
    private String realName;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @NotNull(message = "所属角色不能为空")
    private Long roleId;

    /** 状态：1 启用 0 停用，缺省启用 */
    private Integer status;
}
