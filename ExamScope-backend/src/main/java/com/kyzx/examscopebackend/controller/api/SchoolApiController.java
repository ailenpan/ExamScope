package com.kyzx.examscopebackend.controller.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.common.Maps;
import com.kyzx.examscopebackend.common.PageResult;
import com.kyzx.examscopebackend.entity.*;
import com.kyzx.examscopebackend.service.CrudServices;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/schools")
public class SchoolApiController {
    private final CrudServices.SchoolService schoolService;
    private final CrudServices.SchoolProfileService profileService;
    private final CrudServices.SchoolRankingService rankingService;
    private final CrudServices.SchoolMediaService mediaService;
    private final CrudServices.SchoolProfileFactService factService;
    private final CrudServices.SchoolCampusAddressService addressService;
    private final CrudServices.SchoolSubjectService subjectService;
    private final CrudServices.SchoolNoticeService schoolNoticeService;
    private final CrudServices.MajorCatalogService majorService;
    private final CrudServices.DepartmentService departmentService;
    private final CrudServices.EnrollmentPlanService enrollmentPlanService;
    private final CrudServices.MajorResearchDirectionService majorDirectionService;
    private final CrudServices.MajorScoreLineService scoreLineService;

    public SchoolApiController(
            CrudServices.SchoolService schoolService,
            CrudServices.SchoolProfileService profileService,
            CrudServices.SchoolRankingService rankingService,
            CrudServices.SchoolMediaService mediaService,
            CrudServices.SchoolProfileFactService factService,
            CrudServices.SchoolCampusAddressService addressService,
            CrudServices.SchoolSubjectService subjectService,
            CrudServices.SchoolNoticeService schoolNoticeService,
            CrudServices.MajorCatalogService majorService,
            CrudServices.DepartmentService departmentService,
            CrudServices.EnrollmentPlanService enrollmentPlanService,
            CrudServices.MajorResearchDirectionService majorDirectionService,
            CrudServices.MajorScoreLineService scoreLineService
    ) {
        this.schoolService = schoolService;
        this.profileService = profileService;
        this.rankingService = rankingService;
        this.mediaService = mediaService;
        this.factService = factService;
        this.addressService = addressService;
        this.subjectService = subjectService;
        this.schoolNoticeService = schoolNoticeService;
        this.majorService = majorService;
        this.departmentService = departmentService;
        this.enrollmentPlanService = enrollmentPlanService;
        this.majorDirectionService = majorDirectionService;
        this.scoreLineService = scoreLineService;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> schools(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String region,
            @RequestParam(defaultValue = "") String majorCode
    ) {
        LambdaQueryWrapper<School> wrapper = new LambdaQueryWrapper<School>()
                .eq(School::getEnabled, 1)
                .orderByAsc(School::getSchoolCode)
                .orderByAsc(School::getId);
        if (!keyword.isBlank()) {
            wrapper.and(q -> q.like(School::getSchoolName, keyword).or().like(School::getSchoolCode, keyword));
        }
        if (!region.isBlank()) {
            wrapper.eq(School::getRegion, region);
        }
        if (!majorCode.isBlank()) {
            List<Long> ids = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                            .eq(MajorCatalog::getEnabled, 1)
                            .likeRight(MajorCatalog::getMajorCode, majorCode))
                    .stream().map(MajorCatalog::getSchoolId).distinct().toList();
            if (ids.isEmpty()) {
                return ApiResponse.ok(new PageResult<>(List.of(), 0, page, size));
            }
            wrapper.in(School::getId, ids);
        }
        Page<School> result = schoolService.page(new Page<>(page, size), wrapper);
        List<Map<String, Object>> records = result.getRecords().stream().map(this::schoolRow).toList();
        return ApiResponse.ok(new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @GetMapping("/{id}/profile")
    public ApiResponse<Map<String, Object>> profile(@PathVariable Long id) {
        School school = schoolService.getById(id);
        if (school == null) {
            return ApiResponse.fail("未找到院校信息");
        }
        SchoolProfile profile = selectProfile(id);
        return ApiResponse.ok(Maps.of(
                "schoolId", school.getId(),
                "schoolCode", school.getSchoolCode(),
                "schoolName", school.getSchoolName(),
                "region", school.getRegion(),
                "schoolType", typeText(school),
                "profile", profile == null ? Maps.of() : profile,
                "media", mediaService.list(new LambdaQueryWrapper<SchoolMedia>().eq(SchoolMedia::getSchoolId, id).eq(SchoolMedia::getEnabled, 1).orderByAsc(SchoolMedia::getSortOrder)),
                "rankings", rankingService.list(new LambdaQueryWrapper<SchoolRanking>().eq(SchoolRanking::getSchoolId, id).eq(SchoolRanking::getEnabled, 1).orderByAsc(SchoolRanking::getSortOrder)),
                "facts", factService.list(new LambdaQueryWrapper<SchoolProfileFact>().eq(SchoolProfileFact::getSchoolId, id).eq(SchoolProfileFact::getEnabled, 1).orderByAsc(SchoolProfileFact::getSortOrder)),
                "campusAddresses", addressService.list(new LambdaQueryWrapper<SchoolCampusAddress>().eq(SchoolCampusAddress::getSchoolId, id).eq(SchoolCampusAddress::getEnabled, 1).orderByAsc(SchoolCampusAddress::getSortOrder))
        ));
    }

    @GetMapping("/{id}/majors")
    public ApiResponse<List<Map<String, Object>>> majors(@PathVariable Long id) {
        Map<Long, String> departments = departmentService.list(new LambdaQueryWrapper<Department>().eq(Department::getSchoolId, id))
                .stream().collect(Collectors.toMap(Department::getId, Department::getDeptName, (a, b) -> a));
        Map<Long, List<EnrollmentPlan>> plans = enrollmentPlanService.list(new LambdaQueryWrapper<EnrollmentPlan>()
                        .eq(EnrollmentPlan::getEnabled, 1)
                        .eq(EnrollmentPlan::getSchoolId, id)
                        .orderByDesc(EnrollmentPlan::getYear))
                .stream().filter(plan -> plan.getMajorCatalogId() != null).collect(Collectors.groupingBy(EnrollmentPlan::getMajorCatalogId));
        Map<Long, List<MajorResearchDirection>> directions = majorDirectionService.list(new LambdaQueryWrapper<MajorResearchDirection>()
                        .eq(MajorResearchDirection::getEnabled, 1)
                        .eq(MajorResearchDirection::getSchoolId, id)
                        .orderByAsc(MajorResearchDirection::getSortOrder)
                        .orderByAsc(MajorResearchDirection::getId))
                .stream().filter(direction -> direction.getMajorCatalogId() != null).collect(Collectors.groupingBy(MajorResearchDirection::getMajorCatalogId));
        Map<Long, List<MajorScoreLine>> scoreLines = scoreLineService.list(new LambdaQueryWrapper<MajorScoreLine>()
                        .eq(MajorScoreLine::getEnabled, 1)
                        .eq(MajorScoreLine::getSchoolId, id)
                        .orderByDesc(MajorScoreLine::getYear)
                        .orderByDesc(MajorScoreLine::getUpdateTime)
                        .orderByDesc(MajorScoreLine::getId))
                .stream().filter(scoreLine -> scoreLine.getResearchDirectionId() != null)
                .collect(Collectors.groupingBy(MajorScoreLine::getResearchDirectionId, LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> rows = majorService.list(new LambdaQueryWrapper<MajorCatalog>().eq(MajorCatalog::getEnabled, 1).eq(MajorCatalog::getSchoolId, id).orderByAsc(MajorCatalog::getMajorCode))
                .stream().map(major -> majorRow(major, departments.getOrDefault(major.getDeptId(), "招生学院"), selectCurrentPlan(major, plans.getOrDefault(major.getId(), List.of())), directions.getOrDefault(major.getId(), List.of()), scoreLines)).toList();
        return ApiResponse.ok(rows);
    }

    @GetMapping("/{id}/subjects")
    public ApiResponse<Map<String, Object>> subjects(@PathVariable Long id) {
        List<SchoolSubject> rows = subjectService.list(new LambdaQueryWrapper<SchoolSubject>().eq(SchoolSubject::getEnabled, 1).eq(SchoolSubject::getSchoolId, id).orderByAsc(SchoolSubject::getSortOrder));
        Map<String, List<SchoolSubject>> grouped = rows.stream().collect(Collectors.groupingBy(this::subjectDegreeType, LinkedHashMap::new, Collectors.toList()));
        return ApiResponse.ok(Maps.of(
                "academicRows", grouped.getOrDefault("学术型硕士", List.of()),
                "professionalRows", grouped.getOrDefault("专业型硕士", List.of())
        ));
    }

    @GetMapping("/{id}/notices")
    public ApiResponse<List<Map<String, Object>>> notices(@PathVariable Long id) {
        List<Map<String, Object>> rows = schoolNoticeService.list(new LambdaQueryWrapper<SchoolNotice>()
                        .eq(SchoolNotice::getEnabled, 1)
                        .eq(SchoolNotice::getSchoolId, id)
                        .orderByAsc(SchoolNotice::getSortOrder)
                        .orderByDesc(SchoolNotice::getPublishTime)
                        .orderByDesc(SchoolNotice::getUpdateTime))
                .stream().map(SchoolApiController::schoolNoticeRow).toList();
        return ApiResponse.ok(rows);
    }

    @GetMapping("/{id}/notices/{noticeId}")
    public ApiResponse<Map<String, Object>> notice(@PathVariable Long id, @PathVariable Long noticeId) {
        SchoolNotice notice = schoolNoticeService.getOne(new LambdaQueryWrapper<SchoolNotice>()
                .eq(SchoolNotice::getEnabled, 1)
                .eq(SchoolNotice::getSchoolId, id)
                .eq(SchoolNotice::getId, noticeId)
                .last("limit 1"));
        if (notice == null) {
            return ApiResponse.fail("未找到院校公告");
        }
        return ApiResponse.ok(schoolNoticeRow(notice));
    }

    private String subjectDegreeType(SchoolSubject subject) {
        if (subject.getDegreeType() == null || subject.getDegreeType().isBlank()) {
            return "学术型硕士";
        }
        return subject.getDegreeType();
    }

    private Map<String, Object> schoolRow(School school) {
        SchoolSummary summary = schoolSummary(school.getId());
        SchoolProfile profile = selectProfile(school.getId());
        return Maps.of(
                "id", school.getId(),
                "schoolCode", school.getSchoolCode(),
                "schoolName", school.getSchoolName(),
                "region", school.getRegion(),
                "schoolType", typeText(school),
                "logoUrl", profile == null ? "" : profile.getLogoUrl(),
                "majorCount", summary.majorCount(),
                "enrollCount", summary.enrollCount()
        );
    }

    private String typeText(School school) {
        if (school.getSchoolTypeText() != null && !school.getSchoolTypeText().isBlank()) {
            return school.getSchoolTypeText();
        }
        return String.join(" ", Optional.ofNullable(school.getLevelTags()).orElse(""), Optional.ofNullable(school.getSchoolCategory()).orElse("")).trim();
    }

    private SchoolProfile selectProfile(Long schoolId) {
        List<SchoolProfile> profiles = profileService.list(new LambdaQueryWrapper<SchoolProfile>()
                .eq(SchoolProfile::getSchoolId, schoolId)
                .eq(SchoolProfile::getEnabled, 1)
                .orderByDesc(SchoolProfile::getUpdateTime)
                .orderByDesc(SchoolProfile::getId));
        SchoolProfile fallback = profiles.isEmpty() ? null : profiles.get(0);
        for (SchoolProfile profile : profiles) {
            String logo = Optional.ofNullable(profile.getLogoUrl()).orElse("").trim();
            if (!logo.isBlank() && !isDefaultLogo(logo)) {
                return profile;
            }
        }
        return fallback;
    }

    private boolean isDefaultLogo(String logo) {
        return "/static/logo.png".equals(logo) || "static/logo.png".equals(logo);
    }

    public static Map<String, Object> majorRow(MajorCatalog major, String collegeName) {
        return majorRow(major, collegeName, null);
    }

    public static Map<String, Object> majorRow(MajorCatalog major, String collegeName, EnrollmentPlan plan) {
        return majorRow(major, collegeName, plan, List.of());
    }

    public static Map<String, Object> majorRow(MajorCatalog major, String collegeName, EnrollmentPlan plan, List<MajorResearchDirection> directions) {
        return majorRow(major, collegeName, plan, directions, Map.of());
    }

    public static Map<String, Object> majorRow(MajorCatalog major, String collegeName, EnrollmentPlan plan, List<MajorResearchDirection> directions, Map<Long, List<MajorScoreLine>> scoreLines) {
        MajorResearchDirection direction = directions == null || directions.isEmpty() ? null : directions.get(0);
        return Maps.of(
                "id", major.getId(),
                "year", major.getYear(),
                "schoolId", major.getSchoolId(),
                "deptId", major.getDeptId(),
                "majorDictionaryId", major.getMajorDictionaryId(),
                "majorCode", major.getMajorCode(),
                "majorName", major.getMajorName(),
                "collegeName", collegeName,
                "majorDirection", major.getMajorDirection(),
                "studyType", plan != null && plan.getStudyType() != null && !plan.getStudyType().isBlank() ? plan.getStudyType() : major.getStudyType(),
                "directionCode", direction == null || direction.getDirectionCode() == null || direction.getDirectionCode().isBlank() ? "00" : direction.getDirectionCode(),
                "researchDir", direction == null ? major.getResearchDir() : direction.getResearchDir(),
                "enrollmentNum", plan != null && plan.getPlanTotal() != null ? plan.getPlanTotal() : major.getEnrollmentNum(),
                "catalogEnrollmentNum", major.getEnrollmentNum(),
                "examType", direction == null ? major.getExamType() : direction.getExamType(),
                "politics", direction == null ? major.getPolitics() : direction.getPolitics(),
                "foreignLang", direction == null ? major.getForeignLang() : direction.getForeignLang(),
                "majorSubject1", direction == null ? major.getMajorSubject1() : direction.getMajorSubject1(),
                "majorSubject2", direction == null ? major.getMajorSubject2() : direction.getMajorSubject2(),
                "referenceBooks", direction == null ? major.getReferenceBooks() : direction.getReferenceBooks(),
                "remarks", direction == null ? major.getRemarks() : direction.getRemarks(),
                "directions", directions == null ? List.of() : directions.stream().map(item -> SchoolApiController.directionRow(item, scoreLines.getOrDefault(item.getId(), List.of()))).toList(),
                "currentPlan", plan == null ? Maps.of() : planRow(plan)
        );
    }

    public static Map<String, Object> directionRow(MajorResearchDirection direction) {
        return directionRow(direction, List.of());
    }

    public static Map<String, Object> directionRow(MajorResearchDirection direction, List<MajorScoreLine> scoreLines) {
        MajorScoreLine scoreLine = scoreLines == null || scoreLines.isEmpty() ? null : scoreLines.get(0);
        return Maps.of(
                "id", direction.getId(),
                "schoolId", direction.getSchoolId(),
                "deptId", direction.getDeptId(),
                "majorCatalogId", direction.getMajorCatalogId(),
                "year", direction.getYear(),
                "directionCode", direction.getDirectionCode() == null || direction.getDirectionCode().isBlank() ? "00" : direction.getDirectionCode(),
                "researchDir", direction.getResearchDir(),
                "enrollmentNum", direction.getEnrollmentNum(),
                "examType", direction.getExamType(),
                "politics", direction.getPolitics(),
                "foreignLang", direction.getForeignLang(),
                "majorSubject1", direction.getMajorSubject1(),
                "majorSubject2", direction.getMajorSubject2(),
                "referenceBooks", direction.getReferenceBooks(),
                "remarks", direction.getRemarks(),
                "scoreLine", scoreLine == null ? Maps.of() : scoreLineRow(scoreLine),
                "scoreLines", scoreLines == null ? List.of() : scoreLines.stream().map(SchoolApiController::scoreLineRow).toList(),
                "sortOrder", direction.getSortOrder(),
                "enabled", direction.getEnabled()
        );
    }

    public static Map<String, Object> scoreLineRow(MajorScoreLine scoreLine) {
        return Maps.of(
                "id", scoreLine.getId(),
                "year", scoreLine.getYear(),
                "totalScore", scoreLine.getTotalScore(),
                "politicsScore", scoreLine.getPoliticsScore(),
                "foreignLangScore", scoreLine.getForeignLangScore(),
                "majorSubject1Score", scoreLine.getMajorSubject1Score(),
                "majorSubject2Score", scoreLine.getMajorSubject2Score()
        );
    }

    public static Map<String, Object> schoolNoticeRow(SchoolNotice notice) {
        return Maps.of(
                "id", notice.getId(),
                "title", notice.getTitle(),
                "summary", notice.getSummary(),
                "content", notice.getContent(),
                "publishTime", notice.getPublishTime(),
                "sortOrder", notice.getSortOrder(),
                "updateTime", notice.getUpdateTime()
        );
    }

    public static Map<String, Object> planRow(EnrollmentPlan plan) {
        return Maps.of(
                "id", plan.getId(),
                "schoolId", plan.getSchoolId(),
                "deptId", plan.getDeptId(),
                "majorCatalogId", plan.getMajorCatalogId(),
                "researchDirectionId", plan.getResearchDirectionId(),
                "year", plan.getYear(),
                "planTotal", plan.getPlanTotal(),
                "recommendExemptNum", plan.getRecommendExemptNum(),
                "unifiedExamNum", plan.getUnifiedExamNum(),
                "studyType", plan.getStudyType(),
                "durationYears", plan.getDurationYears(),
                "tuition", plan.getTuition(),
                "remarks", plan.getRemarks()
        );
    }

    public static EnrollmentPlan selectCurrentPlan(MajorCatalog major, List<EnrollmentPlan> plans) {
        if (plans == null || plans.isEmpty()) {
            return null;
        }
        for (EnrollmentPlan plan : plans) {
            if (Objects.equals(plan.getYear(), major.getYear())) {
                return plan;
            }
        }
        return plans.get(0);
    }

    private SchoolSummary schoolSummary(Long schoolId) {
        List<MajorCatalog> allMajors = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                .eq(MajorCatalog::getSchoolId, schoolId)
                .eq(MajorCatalog::getEnabled, 1));
        Integer latestYear = allMajors.stream()
                .map(MajorCatalog::getYear)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(null);
        List<MajorCatalog> majors = latestYear == null
                ? allMajors
                : allMajors.stream().filter(major -> Objects.equals(major.getYear(), latestYear)).toList();
        List<Long> majorIds = majors.stream().map(MajorCatalog::getId).filter(Objects::nonNull).toList();
        Map<Long, Integer> planTotals = majorIds.isEmpty()
                ? Map.of()
                : enrollmentPlanService.list(planWrapper(schoolId, latestYear, majorIds)).stream()
                        .filter(plan -> plan.getMajorCatalogId() != null)
                        .collect(Collectors.groupingBy(EnrollmentPlan::getMajorCatalogId, Collectors.summingInt(plan -> plan.getPlanTotal() == null ? 0 : plan.getPlanTotal())));
        int enrollCount = majors.stream()
                .mapToInt(major -> planTotals.containsKey(major.getId())
                        ? planTotals.get(major.getId())
                        : (major.getEnrollmentNum() == null ? 0 : major.getEnrollmentNum()))
                .sum();
        return new SchoolSummary(majors.size(), enrollCount);
    }

    private LambdaQueryWrapper<EnrollmentPlan> planWrapper(Long schoolId, Integer latestYear, List<Long> majorIds) {
        LambdaQueryWrapper<EnrollmentPlan> wrapper = new LambdaQueryWrapper<EnrollmentPlan>()
                .eq(EnrollmentPlan::getSchoolId, schoolId)
                .eq(EnrollmentPlan::getEnabled, 1)
                .in(EnrollmentPlan::getMajorCatalogId, majorIds);
        if (latestYear != null) {
            wrapper.eq(EnrollmentPlan::getYear, latestYear);
        }
        return wrapper;
    }

    private record SchoolSummary(int majorCount, int enrollCount) {}
}
