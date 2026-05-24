package com.example.worldapi.service;

import com.example.worldapi.dto.CityCreateDTO;
import com.example.worldapi.dto.CityUpdateDTO;
import com.example.worldapi.entity.City;

import java.util.List;

/**
 * City 業務邏輯介面。
 * <p>
 * 透過「介面 + 實作」分離，方便日後替換實作或寫單元測試 (mock)。
 * </p>
 */
public interface CityService {

    /** 列出所有城市 */
    List<City> listAll();

    /** 依 ID 取得單一城市；找不到應拋出 BusinessException(NOT_FOUND) */
    City getById(Integer id);

    /** 新增城市，回傳已存好的 entity（含自動產生的 id） */
    City create(CityCreateDTO dto);

    /** 更新整筆城市資料 */
    City update(Integer id, CityUpdateDTO dto);

    /** 只更新人口數 */
    City patchPopulation(Integer id, Integer population);

    /** 刪除城市 */
    void delete(Integer id);

    /** 依國家代碼列出城市（呼叫 XML 中的 selectByCountryCode） */
    List<City> listByCountryCode(String code);

    /** 教學示範：故意觸發 rollback 的方法 */
    void demoRollback();
}
