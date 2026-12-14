package com.livestock.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class HandleDTO {

    @NotBlank(message = "请填写处理说明")
    private String handleRemark;
}
