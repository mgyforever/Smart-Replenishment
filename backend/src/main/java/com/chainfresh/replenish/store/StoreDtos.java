package com.chainfresh.replenish.store;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class StoreDtos {

    private StoreDtos() {
    }

    public record StoreRequest(
            @NotBlank(message = "门店编码不能为空")
            @Pattern(regexp = "^[A-Za-z0-9_-]{2,20}$", message = "门店编码须为2-20位字母、数字、下划线或短横线")
            String code,
            @NotBlank(message = "门店名称不能为空") @Size(min = 2, max = 50, message = "门店名称长度为2-50个字符")
            String name,
            @NotBlank(message = "所属区域不能为空") @Size(max = 30, message = "所属区域最多30个字符")
            String region,
            @NotBlank(message = "门店地址不能为空") @Size(max = 120, message = "门店地址最多120个字符")
            String address,
            @NotBlank(message = "负责人不能为空") @Size(max = 30, message = "负责人最多30个字符")
            String managerName,
            @NotBlank(message = "联系电话不能为空")
            @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "联系电话格式不正确")
            String phone,
            Boolean isActive) {
    }
}
