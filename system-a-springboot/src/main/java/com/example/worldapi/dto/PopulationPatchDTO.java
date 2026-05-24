package com.example.worldapi.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 只更新人口數的請求 DTO（給 PATCH 使用）。
 */
@Data
public class PopulationPatchDTO {

    /** 新人口數：必填且不能小於 0 */
    @NotNull
    @Min(0)
    private Integer population;
}
