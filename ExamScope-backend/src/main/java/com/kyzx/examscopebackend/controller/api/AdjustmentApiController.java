package com.kyzx.examscopebackend.controller.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.common.Maps;
import com.kyzx.examscopebackend.common.PageResult;
import com.kyzx.examscopebackend.entity.AdjustmentNotice;
import com.kyzx.examscopebackend.entity.MajorCatalog;
import com.kyzx.examscopebackend.entity.MajorResearchDirection;
import com.kyzx.examscopebackend.entity.School;
import com.kyzx.examscopebackend.service.CrudServices;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/adjustments")
public class AdjustmentApiController {
    private final CrudServices.AdjustmentNoticeService adjustmentNoticeService;
    private final CrudServices.SchoolService schoolService;
    private final CrudServices.MajorCatalogService majorService;
    private final CrudServices.MajorResearchDirectionService directionService;

    public AdjustmentApiController(
            CrudServices.AdjustmentNoticeService adjustmentNoticeService,
            CrudServices.SchoolService schoolService,
            CrudServices.MajorCatalogService majorService,
            CrudServices.MajorResearchDirectionService directionService
    ) {
        this.adjustmentNoticeService = adjustmentNoticeService;
        this.schoolService = schoolService;
        this.majorService = majorService;
        this.directionService = directionService;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) Long schoolId,
            @RequestParam(defaultValue = "") String majorCode,
            @RequestParam(defaultValue = "") String region,
            @RequestParam(defaultValue = "") String studyType,
            @RequestParam(required = false) BigDecimal minScore
    ) {
        Set<Long> regionSchoolIds = Set.of();
        if (!region.isBlank()) {
            regionSchoolIds = schoolService.list(new LambdaQueryWrapper<School>()
                            .eq(School::getEnabled, 1)
                            .eq(School::getRegion, region))
                    .stream().map(School::getId).collect(Collectors.toSet());
            if (regionSchoolIds.isEmpty()) {
                return ApiResponse.ok(new PageResult<>(List.of(), 0, page, size));
            }
        }

        Set<Long> codeMajorIds = Set.of();
        if (!majorCode.isBlank()) {
            codeMajorIds = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                            .eq(MajorCatalog::getEnabled, 1)
                            .likeRight(MajorCatalog::getMajorCode, majorCode))
                    .stream().map(MajorCatalog::getId).collect(Collectors.toSet());
            if (codeMajorIds.isEmpty()) {
                return ApiResponse.ok(new PageResult<>(List.of(), 0, page, size));
            }
        }

        Set<Long> studyTypeMajorIds = Set.of();
        if (!studyType.isBlank()) {
            studyTypeMajorIds = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                            .eq(MajorCatalog::getEnabled, 1)
                            .like(MajorCatalog::getStudyType, studyType))
                    .stream().map(MajorCatalog::getId).collect(Collectors.toSet());
        }

        Set<Long> keywordSchoolIds = Set.of();
        Set<Long> keywordMajorIds = Set.of();
        Set<Long> keywordDirectionIds = Set.of();
        if (!keyword.isBlank()) {
            keywordSchoolIds = schoolService.list(new LambdaQueryWrapper<School>()
                            .eq(School::getEnabled, 1)
                            .and(q -> q.like(School::getSchoolName, keyword)
                                    .or().like(School::getSchoolCode, keyword)
                                    .or().like(School::getRegion, keyword)))
                    .stream().map(School::getId).collect(Collectors.toSet());
            keywordMajorIds = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                            .eq(MajorCatalog::getEnabled, 1)
                            .and(q -> q.like(MajorCatalog::getMajorName, keyword)
                                    .or().like(MajorCatalog::getMajorCode, keyword)
                                    .or().like(MajorCatalog::getResearchDir, keyword)))
                    .stream().map(MajorCatalog::getId).collect(Collectors.toSet());
            keywordDirectionIds = directionService.list(new LambdaQueryWrapper<MajorResearchDirection>()
                            .eq(MajorResearchDirection::getEnabled, 1)
                            .and(q -> q.like(MajorResearchDirection::getResearchDir, keyword)
                                    .or().like(MajorResearchDirection::getDirectionCode, keyword)))
                    .stream().map(MajorResearchDirection::getId).collect(Collectors.toSet());
        }

        LambdaQueryWrapper<AdjustmentNotice> wrapper = new LambdaQueryWrapper<AdjustmentNotice>()
                .eq(AdjustmentNotice::getEnabled, 1)
                .eq(AdjustmentNotice::getPublished, 1)
                .orderByAsc(AdjustmentNotice::getSortOrder)
                .orderByDesc(AdjustmentNotice::getUpdateTime)
                .orderByDesc(AdjustmentNotice::getId);
        if (schoolId != null) {
            wrapper.eq(AdjustmentNotice::getSchoolId, schoolId);
        }
        if (!regionSchoolIds.isEmpty()) {
            wrapper.in(AdjustmentNotice::getSchoolId, regionSchoolIds);
        }
        if (!codeMajorIds.isEmpty()) {
            wrapper.in(AdjustmentNotice::getMajorCatalogId, codeMajorIds);
        }
        if (!studyType.isBlank()) {
            final Set<Long> matchedStudyTypeMajorIds = studyTypeMajorIds;
            wrapper.and(q -> {
                q.like(AdjustmentNotice::getStudyType, studyType);
                if (!matchedStudyTypeMajorIds.isEmpty()) {
                    q.or().in(AdjustmentNotice::getMajorCatalogId, matchedStudyTypeMajorIds);
                }
            });
        }
        if (minScore != null) {
            wrapper.le(AdjustmentNotice::getMinScore, minScore);
        }
        if (!keyword.isBlank()) {
            final Set<Long> matchedSchoolIds = keywordSchoolIds;
            final Set<Long> matchedMajorIds = keywordMajorIds;
            final Set<Long> matchedDirectionIds = keywordDirectionIds;
            wrapper.and(q -> {
                q.like(AdjustmentNotice::getTitle, keyword)
                        .or().like(AdjustmentNotice::getContent, keyword)
                        .or().like(AdjustmentNotice::getStudyType, keyword);
                if (!matchedSchoolIds.isEmpty()) {
                    q.or().in(AdjustmentNotice::getSchoolId, matchedSchoolIds);
                }
                if (!matchedMajorIds.isEmpty()) {
                    q.or().in(AdjustmentNotice::getMajorCatalogId, matchedMajorIds);
                }
                if (!matchedDirectionIds.isEmpty()) {
                    q.or().in(AdjustmentNotice::getResearchDirectionId, matchedDirectionIds);
                }
            });
        }
        Page<AdjustmentNotice> result = adjustmentNoticeService.page(new Page<>(page, size), wrapper);
        List<Map<String, Object>> records = rows(result.getRecords());
        return ApiResponse.ok(new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        AdjustmentNotice item = adjustmentNoticeService.getOne(new LambdaQueryWrapper<AdjustmentNotice>()
                .eq(AdjustmentNotice::getId, id)
                .eq(AdjustmentNotice::getEnabled, 1)
                .eq(AdjustmentNotice::getPublished, 1)
                .last("limit 1"));
        if (item == null) {
            return ApiResponse.fail("未找到调剂信息");
        }
        return ApiResponse.ok(rows(List.of(item)).get(0));
    }

    private List<Map<String, Object>> rows(List<AdjustmentNotice> notices) {
        if (notices.isEmpty()) {
            return List.of();
        }
        Set<Long> schoolIds = notices.stream().map(AdjustmentNotice::getSchoolId).collect(Collectors.toSet());
        Set<Long> majorIds = notices.stream().map(AdjustmentNotice::getMajorCatalogId).filter(id -> id != null).collect(Collectors.toSet());
        Set<Long> directionIds = notices.stream().map(AdjustmentNotice::getResearchDirectionId).filter(id -> id != null).collect(Collectors.toSet());
        Map<Long, School> schools = schoolIds.isEmpty()
                ? Map.of()
                : schoolService.listByIds(schoolIds).stream().collect(Collectors.toMap(School::getId, Function.identity(), (a, b) -> a));
        Map<Long, MajorCatalog> majors = majorIds.isEmpty()
                ? Map.of()
                : majorService.listByIds(majorIds).stream().collect(Collectors.toMap(MajorCatalog::getId, Function.identity(), (a, b) -> a));
        Map<Long, MajorResearchDirection> directions = directionIds.isEmpty()
                ? Map.of()
                : directionService.listByIds(directionIds).stream().collect(Collectors.toMap(MajorResearchDirection::getId, Function.identity(), (a, b) -> a));
        return notices.stream().map(item -> row(
                item,
                lookup(schools, item.getSchoolId()),
                lookup(majors, item.getMajorCatalogId()),
                lookup(directions, item.getResearchDirectionId())
        )).toList();
    }

    private <T> T lookup(Map<Long, T> rows, Long id) {
        return id == null ? null : rows.get(id);
    }

    private Map<String, Object> row(AdjustmentNotice item, School school, MajorCatalog major, MajorResearchDirection direction) {
        return Maps.of(
                "id", item.getId(),
                "title", item.getTitle(),
                "content", item.getContent(),
                "schoolId", item.getSchoolId(),
                "schoolName", school == null ? "" : school.getSchoolName(),
                "region", school == null ? "" : school.getRegion(),
                "majorId", item.getMajorCatalogId(),
                "majorCatalogId", item.getMajorCatalogId(),
                "majorCode", major == null ? "" : major.getMajorCode(),
                "majorName", major == null ? "" : major.getMajorName(),
                "researchDirectionId", item.getResearchDirectionId(),
                "directionCode", direction == null ? "" : direction.getDirectionCode(),
                "researchDir", direction == null ? "" : direction.getResearchDir(),
                "quota", item.getQuota(),
                "minScore", item.getMinScore(),
                "studyType", !isBlank(item.getStudyType()) ? item.getStudyType() : (major == null ? "" : major.getStudyType()),
                "published", item.getPublished(),
                "sortOrder", item.getSortOrder(),
                "createTime", item.getCreateTime(),
                "updateTime", item.getUpdateTime()
        );
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
