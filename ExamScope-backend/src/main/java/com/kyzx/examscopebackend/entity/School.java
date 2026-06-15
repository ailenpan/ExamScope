package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("school")
public class School extends BaseEntity {
    private String schoolCode;
    private String schoolName;
    private String region;
    private String schoolCategory;
    private String levelTags;
    private String schoolTypeText;
    private Integer majorCount;
    private Integer enrollCount;
}
