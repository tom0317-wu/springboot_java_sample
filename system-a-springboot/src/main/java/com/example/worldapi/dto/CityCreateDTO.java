package com.example.worldapi.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 建立城市的請求 DTO。
 * <p>
 * 用 Jakarta Bean Validation 註解，在 Controller 加 {@code @Valid} 時會自動驗證。
 * </p>
 */
@Data
public class CityCreateDTO {

    /** 城市名稱：不可空白、長度 <= 35（對應 DB CHAR(35)） */
    @NotBlank
    @Size(max = 35)
    private String name;

    /** 國家代碼：固定 3 碼 */
    @NotBlank
    @Size(min = 3, max = 3)
    private String countryCode;

    /** 行政區：不可空白 */
    @NotBlank
    private String district;

    /** 人口數：必填且不能小於 0 */
    @NotNull
    @Min(0)
    private Integer population;
}
