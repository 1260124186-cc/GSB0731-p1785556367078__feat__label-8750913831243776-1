package com.rubber.inventory.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色VO
 */
@Data
public class RoleVO {

    private Long id;

    private String roleName;

    private String roleCode;

    private String description;

    private Integer status;

    private Integer sortOrder;

    private LocalDateTime createTime;

    /**
     * 权限ID列表
     */
    private List<Long> permissionIds;
}
