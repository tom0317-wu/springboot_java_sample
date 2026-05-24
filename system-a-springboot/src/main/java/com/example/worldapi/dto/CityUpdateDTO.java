package com.example.worldapi.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新城市的請求 DTO（給 PUT 使用，需提供全部欄位）。
 */
@Data
public class CityUpdateDTO {

    @NotBlank
    @Size(max = 35)
    private String name;

    @NotBlank
    @Size(min = 3, max = 3)
    private String countryCode;

    @NotBlank
    private String district;

    @NotNull
    @Min(0)
    private Integer population;
}
