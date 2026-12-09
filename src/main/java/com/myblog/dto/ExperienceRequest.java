package com.myblog.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ExperienceRequest(
        @NotNull(message = "请输入年份")
        @Digits(integer = 4, fraction = 0, message = "年份必须为整数")
        @Min(value = 1, message = "年份必须在 1 到 9999 之间")
        @Max(value = 9999, message = "年份必须在 1 到 9999 之间") BigDecimal year,
        @NotBlank(message = "请输入标题")
        @Size(max = 200, message = "标题最多 200 个字符") String title,
        @NotBlank(message = "请输入类别")
        @Size(max = 60, message = "类别最多 60 个字符") String category,
        @NotBlank(message = "请输入描述")
        @Size(max = 2000, message = "描述最多 2000 个字符") String description) {
}
