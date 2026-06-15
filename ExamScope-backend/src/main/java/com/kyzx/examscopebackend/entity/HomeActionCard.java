package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("home_action_card")
public class HomeActionCard extends BaseEntity {
    private String title;
    private String subtitle;
    private String themeColor;
    private String linkTarget;
    private Integer sortOrder;
}
