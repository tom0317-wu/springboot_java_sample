package com.example.worldapi.service.impl;

import com.example.worldapi.common.ResultCode;
import com.example.worldapi.dto.CityCreateDTO;
import com.example.worldapi.dto.CityUpdateDTO;
import com.example.worldapi.entity.City;
import com.example.worldapi.exception.BusinessException;
import com.example.worldapi.mapper.CityMapper;
import com.example.worldapi.service.CityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * {@link CityService} 的實作。
 * <p>
 * 透過 MyBatis-Plus 的 {@link CityMapper} 完成資料庫存取。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor // Lombok 會自動產生 constructor 注入 mapper
public class CityServiceImpl implements CityService {

    private final CityMapper cityMapper;

    @Override
    public List<City> listAll() {
        // selectList(null) 表示沒有 where 條件 = 查全部
        return cityMapper.selectList(null);
    }

    @Override
    public City getById(Integer id) {
        // selectById 是 MyBatis-Plus 內建方法
        City city = cityMapper.selectById(id);
        if (city == null) {
            // 查不到就拋商業例外，由 GlobalExceptionHandler 統一處理
            throw new BusinessException(ResultCode.NOT_FOUND, "找不到 id=" + id + " 的城市");
        }
        return city;
    }

    @Override
    @Transactional
    public City create(CityCreateDTO dto) {
        // 把 DTO 轉成 Entity（教學階段直接 new + set，清楚易懂）
        City city = new City();
        city.setName(dto.getName());
        city.setCountryCode(dto.getCountryCode());
        city.setDistrict(dto.getDistrict());
        city.setPopulation(dto.getPopulation());

        // insert 後 city.id 會被回填（因為 @TableId(IdType.AUTO)）
        cityMapper.insert(city);
        log.info("已新增城市：id={}, name={}", city.getId(), city.getName());
        return city;
    }

    @Override
    @Transactional
    public City update(Integer id, CityUpdateDTO dto) {
        // 先確認資料存在（順便重用 NOT_FOUND 行為）
        City exists = getById(id);
        exists.setName(dto.getName());
        exists.setCountryCode(dto.getCountryCode());
        exists.setDistrict(dto.getDistrict());
        exists.setPopulation(dto.getPopulation());

        cityMapper.updateById(exists);
        return exists;
    }

    @Override
    @Transactional
    public City patchPopulation(Integer id, Integer population) {
        City exists = getById(id);
        exists.setPopulation(population);
        cityMapper.updateById(exists);
        return exists;
    }

    @Override
    @Transactional
    public void delete(Integer id) {
        // 先確認存在，沒有的話直接 throw NOT_FOUND
        getById(id);
        cityMapper.deleteById(id);
    }

    @Override
    public List<City> listByCountryCode(String code) {
        // 呼叫 XML 中定義的方法
        return cityMapper.selectByCountryCode(code);
    }

    /**
     * 教學示範：先成功 insert 一筆，然後故意 throw RuntimeException。
     * <p>
     * 因為方法掛 @Transactional 且 RuntimeException 屬於 unchecked exception，
     * Spring 會自動 rollback，所以執行完資料庫看不到那筆資料 —— 證明交易有效。
     * </p>
     */
    @Override
    @Transactional
    public void demoRollback() {
        City city = new City();
        city.setName("RollbackCity");
        city.setCountryCode("ZZZ");
        city.setDistrict("Demo");
        city.setPopulation(1);
        cityMapper.insert(city);
        log.info("示範 insert 成功，id={}，接下來要刻意拋例外觸發 rollback", city.getId());

        // 故意拋出例外讓交易回滾，事後查 DB 應找不到 name='RollbackCity' 的資料
        throw new RuntimeException("故意觸發 rollback（這是教學示範）");
    }
}
