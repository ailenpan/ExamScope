package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("major_dictionary")
public class MajorDictionary extends BaseEntity {
    private String majorCode;
    private String majorName;
    private String degreeType;
    private String categoryCode;
    private Integer sortOrder;
}
