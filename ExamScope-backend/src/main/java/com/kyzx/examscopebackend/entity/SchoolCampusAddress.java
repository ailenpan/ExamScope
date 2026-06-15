package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("school_campus_address")
public class SchoolCampusAddress extends BaseEntity {
    private Long schoolId;
    private String campusName;
    private String address;
    private Integer sortOrder;
}
