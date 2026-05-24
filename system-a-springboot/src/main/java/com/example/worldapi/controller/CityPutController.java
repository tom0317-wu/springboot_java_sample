package com.example.worldapi.controller;

import com.example.worldapi.common.ApiResponse;
import com.example.worldapi.dto.CityUpdateDTO;
import com.example.worldapi.entity.City;
import com.example.worldapi.service.CityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 城市完整更新 API（PUT）。
 */
@Tag(name = "城市更新", description = "整筆覆蓋更新城市資料")
@RestController
@RequiredArgsConstructor
public class CityPutController {

    private final CityService cityService;

    @Operation(summary = "整筆更新城市")
    @PutMapping("/api/city/{id}")
    public ResponseEntity<ApiResponse<City>> update(
            @PathVariable("id") Integer id,
            @Valid @RequestBody CityUpdateDTO dto) {
        City updated = cityService.update(id, dto);
        return ResponseEntity.ok(ApiResponse.ok(updated));
    }
}
