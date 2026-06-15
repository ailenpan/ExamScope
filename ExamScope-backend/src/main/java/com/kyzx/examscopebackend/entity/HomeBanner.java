package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("home_banner")
public class HomeBanner extends BaseEntity {
    private String title;
    private String subtitle;
    private String imageUrl;
    private String linkTarget;
    private Integer sortOrder;
}
