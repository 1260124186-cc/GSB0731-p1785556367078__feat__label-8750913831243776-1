package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 原料品类实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_material_category")
public class MaterialCategory extends BaseEntity {

    /**
     * 品类名称
     */
    private String categoryName;

    /**
     * 品类编码
     */
    private String categoryCode;

    /**
     * 父级ID
     */
    private Long parentId;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 状态：0-禁用，1-正常
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;
}
