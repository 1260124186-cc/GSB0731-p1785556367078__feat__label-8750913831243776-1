package com.rubber.inventory.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户VO
 */
@Data
public class UserVO {

    private Long id;

    private String username;

    private String realName;

    private String phone;

    private String email;

    private Integer status;

    private String avatar;

    private String remark;

    private LocalDateTime createTime;

    /**
     * 角色列表
     */
    private List<RoleVO> roles;

    /**
     * 权限编码列表
     */
    private List<String> permissions;
}
