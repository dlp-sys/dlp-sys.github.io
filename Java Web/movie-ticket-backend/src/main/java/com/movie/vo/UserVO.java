package com.movie.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户信息视图对象（不返回 password 字段）
 */
@Data
public class UserVO implements Serializable {

    private Long id;
    private String username;
    private String phone;
    private String email;
    private String nickname;
    private String avatar;
    private Integer gender;
    private Integer status;
    /** 管理员所属影院 ID；NULL 表示全域管理员 */
    private Long cinemaId;
    private List<String> roles;
    private LocalDateTime createTime;
}
