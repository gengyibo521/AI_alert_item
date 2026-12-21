package com.gengyibo.dao.vo;

import lombok.Data;
import java.util.List;

/**
 * 用户端菜单VO
 */
@Data
public class PortalMenuVO {
    
    // 用户信息
    private Long userId;
    private String username;
    private String realName;
    private String role;
    
    // 菜单列表
    private List<String> menus;
    
    // 权限列表
    private List<String> permissions;
}
