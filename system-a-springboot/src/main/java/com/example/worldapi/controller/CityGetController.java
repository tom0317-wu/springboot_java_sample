package com.example.worldapi.controller;

import com.example.worldapi.common.ApiResponse;
import com.example.worldapi.entity.City;
import com.example.worldapi.service.CityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 城市查詢 API（GET）。
 */
@Tag(name = "城市查詢", description = "提供查詢城市資料的 GET API")
@RestController
@RequestMapping("/api/city")
@RequiredArgsConstructor
public class CityGetController {

    private final CityService cityService;

    /**
     * 列出全部城市；若帶 ?country=USA 則只查該國家。
     */
    @Operation(summary = "列出城市", description = "可選擇用 country 參數依國家代碼過濾")
    @GetMapping("")
    public ResponseEntity<ApiResponse<List<City>>> list(
            @RequestParam(value = "country", required = false) String country) {
        // 有帶 country 就走 mapper.xml 的方法；沒帶就全查
        List<City> data = (country == null || country.isBlank())
                ? cityService.listAll()
                : cityService.listByCountryCode(country);
        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    /**
     * 取單一城市。
     */
    @Operation(summary = "取得單一城市")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<City>> getOne(@PathVariable("id") Integer id) {
        City city = cityService.getById(id);
        return ResponseEntity.ok(ApiResponse.ok(city));
    }
}
