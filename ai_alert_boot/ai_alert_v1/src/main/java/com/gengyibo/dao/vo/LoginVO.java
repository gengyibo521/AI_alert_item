package com.gengyibo.dao.vo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class LoginVO {
    private Long userId;
    private String username;
    private String realName;
    private String role;
    private String token;
    private String phone;
    private Integer status;
    private LocalDateTime createTime;
}
