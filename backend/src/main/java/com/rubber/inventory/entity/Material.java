package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 原料实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_material")
public class Material extends BaseEntity {

    /**
     * 原料编号
     */
    private String materialCode;

    /**
     * 原料名称
     */
    private String materialName;

    /**
     * 品类ID
     */
    private Long categoryId;

    /**
     * 等级
     */
    private String grade;

    /**
     * 单位
     */
    private String unit;

    /**
     * 规格
     */
    private String spec;

    /**
     * 最低库存警戒线
     */
    private BigDecimal minStock;

    /**
     * 保质期天数
     */
    private Integer shelfLifeDays;

    /**
     * 状态：0-禁用，1-正常
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;
}
