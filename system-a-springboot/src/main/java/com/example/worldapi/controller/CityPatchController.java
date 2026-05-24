package com.example.worldapi.controller;

import com.example.worldapi.common.ApiResponse;
import com.example.worldapi.dto.PopulationPatchDTO;
import com.example.worldapi.entity.City;
import com.example.worldapi.service.CityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 城市部分更新 API（PATCH）：只更新人口數。
 */
@Tag(name = "城市部分更新", description = "只更新指定欄位（人口）")
@RestController
@RequiredArgsConstructor
public class CityPatchController {

    private final CityService cityService;

    /**
     * 更新指定城市的人口數。
     *
     * <p><b>注意：必須以 JSON body 傳入</b>，例如：
     * <pre>{@code curl -X PATCH http://localhost:8080/api/city/1/population \
     *      -H "Content-Type: application/json" \
     *      -H "X-Auth-Token: demo-token-x" \
     *      -d '{"population": 1234567}' }</pre>
     * 不支援 query string（如 {@code ?population=123}），那樣會 400/500。
     */
    @Operation(summary = "更新城市人口數（JSON body）")
    @PatchMapping("/api/city/{id}/population")
    public ResponseEntity<ApiResponse<City>> patchPopulation(
            @PathVariable("id") Integer id,
            @Valid @RequestBody PopulationPatchDTO dto) {
        City updated = cityService.patchPopulation(id, dto.getPopulation());
        return ResponseEntity.ok(ApiResponse.ok(updated));
    }
}
