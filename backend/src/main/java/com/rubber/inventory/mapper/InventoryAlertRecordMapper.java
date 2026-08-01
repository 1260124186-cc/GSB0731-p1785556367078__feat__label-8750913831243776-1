package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.InventoryAlertRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库存预警处理记录Mapper
 */
@Mapper
public interface InventoryAlertRecordMapper extends BaseMapper<InventoryAlertRecord> {
}
