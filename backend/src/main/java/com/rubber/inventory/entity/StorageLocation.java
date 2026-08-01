package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 库位实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_storage_location")
public class StorageLocation extends BaseEntity {

    /**
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 库位编号
     */
    private String locationCode;

    /**
     * 库位名称
     */
    private String locationName;

    /**
     * 区域
     */
    private String area;

    /**
     * 容量
     */
    private Integer capacity;

    /**
     * 状态：0-禁用，1-正常
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;
}
