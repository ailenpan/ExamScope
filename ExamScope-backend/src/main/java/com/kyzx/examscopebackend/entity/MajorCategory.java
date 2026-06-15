package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("major_category")
public class MajorCategory extends BaseEntity {
    private String code;
    private String name;
    private String degreeType;
    private String parentCode;
    private Integer levelNum;
    private Integer sortOrder;
}
