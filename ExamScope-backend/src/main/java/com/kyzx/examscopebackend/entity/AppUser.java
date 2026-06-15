package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("app_user")
public class AppUser extends BaseEntity {
    private String openid;
    private String nickname;
    private String avatarUrl;
    private BigDecimal prelimPolitics;
    private BigDecimal prelimEnglish;
    private BigDecimal prelimMath;
    private BigDecimal prelimMajor;
    private String status;
}
