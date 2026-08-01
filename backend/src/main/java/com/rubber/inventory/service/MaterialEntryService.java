package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.MaterialEntryDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.MaterialEntry;
import com.rubber.inventory.vo.MaterialEntryVO;

/**
 * 原料入库Service接口
 */
public interface MaterialEntryService extends IService<MaterialEntry> {

    /**
     * 分页查询入库记录
     */
    PageResult<MaterialEntryVO> page(QueryDTO queryDTO);

    /**
     * 获取入库详情
     */
    MaterialEntryVO getDetail(Long id);

    /**
     * 新增入库单
     */
    void create(MaterialEntryDTO dto);

    /**
     * 修改入库单
     */
    void update(MaterialEntryDTO dto);

    /**
     * 删除入库单
     */
    void delete(Long id);

    /**
     * 生成入库单号
     */
    String generateEntryNo();
}
