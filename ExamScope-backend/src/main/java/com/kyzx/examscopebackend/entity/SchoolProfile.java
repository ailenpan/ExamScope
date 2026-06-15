package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("school_profile")
public class SchoolProfile extends BaseEntity {
    private Long schoolId;
    private String shortName;
    private String englishName;
    private String logoUrl;
    private String coverUrl;
    private String intro;
    private String contactPhone;
    private String officialWebsite;
    private String graduateAdmissionUrl;
    private String sourceUrl;
    private LocalDateTime sourceUpdatedAt;
}
