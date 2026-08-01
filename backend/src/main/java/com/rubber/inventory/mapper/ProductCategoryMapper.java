package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.ProductCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 产品品类Mapper
 */
@Mapper
public interface ProductCategoryMapper extends BaseMapper<ProductCategory> {
}
