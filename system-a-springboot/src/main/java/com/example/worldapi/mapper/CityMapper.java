package com.example.worldapi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.worldapi.entity.City;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * City 的資料存取介面。
 * <p>
 * 繼承 {@link BaseMapper} 後，CRUD 基本方法（selectById, insert, updateById...）都已內建。<br>
 * 額外定義的方法（例如 {@link #selectByCountryCode(String)}）對應到 XML。
 * </p>
 */
public interface CityMapper extends BaseMapper<City> {

    /**
     * 依國家代碼查詢城市清單（對應 CityMapper.xml）。
     *
     * @param code 國家代碼，例如 "USA"
     * @return 該國家的所有城市
     */
    List<City> selectByCountryCode(@Param("code") String code);
}
