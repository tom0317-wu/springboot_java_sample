package com.example.worldapi.controller;

import com.example.worldapi.common.ApiResponse;
import com.example.worldapi.dto.CityCreateDTO;
import com.example.worldapi.entity.City;
import com.example.worldapi.service.CityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 城市新增 API（POST）。
 */
@Tag(name = "城市新增", description = "新增一筆城市資料")
@RestController
@RequiredArgsConstructor
public class CityPostController {

    private final CityService cityService;

    @Operation(summary = "新增城市", description = "驗證通過後寫入資料庫，回傳含新 id 的資料")
    @PostMapping("/api/city")
    public ResponseEntity<ApiResponse<City>> create(@Valid @RequestBody CityCreateDTO dto) {
        City created = cityService.create(dto);
        // 新增成功一般回 201 Created
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created));
    }
}
