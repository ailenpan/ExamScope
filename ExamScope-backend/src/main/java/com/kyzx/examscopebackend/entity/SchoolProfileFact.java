package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("school_profile_fact")
public class SchoolProfileFact extends BaseEntity {
    private Long schoolId;
    private String factKey;
    private String factLabel;
    private String factValue;
    private String unit;
    private Integer sortOrder;
}
