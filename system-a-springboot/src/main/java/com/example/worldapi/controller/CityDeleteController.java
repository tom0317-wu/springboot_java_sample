package com.example.worldapi.controller;

import com.example.worldapi.service.CityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 城市刪除 API（DELETE）。
 */
@Tag(name = "城市刪除", description = "依 id 刪除城市")
@RestController
@RequiredArgsConstructor
public class CityDeleteController {

    private final CityService cityService;

    @Operation(summary = "刪除城市")
    @DeleteMapping("/api/city/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Integer id) {
        cityService.delete(id);
        // 刪除成功通常回 204 No Content
        return ResponseEntity.noContent().build();
    }
}
