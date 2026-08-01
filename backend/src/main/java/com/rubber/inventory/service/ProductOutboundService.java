package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.ProductOutboundDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.ProductOutbound;
import com.rubber.inventory.vo.ProductOutboundVO;

/**
 * 产品出库Service接口
 */
public interface ProductOutboundService extends IService<ProductOutbound> {

    /**
     * 分页查询出库记录
     */
    PageResult<ProductOutboundVO> page(QueryDTO queryDTO);

    /**
     * 获取出库详情
     */
    ProductOutboundVO getDetail(Long id);

    /**
     * 新增出库单
     */
    void create(ProductOutboundDTO dto);

    /**
     * 修改出库单
     */
    void update(ProductOutboundDTO dto);

    /**
     * 删除出库单
     */
    void delete(Long id);

    /**
     * 生成出库单号
     */
    String generateOutboundNo();
}
