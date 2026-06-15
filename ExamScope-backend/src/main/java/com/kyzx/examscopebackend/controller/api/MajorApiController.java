package com.kyzx.examscopebackend.controller.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.common.Maps;
import com.kyzx.examscopebackend.common.PageResult;
import com.kyzx.examscopebackend.entity.*;
import com.kyzx.examscopebackend.service.CrudServices;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/majors")
public class MajorApiController {
    private final CrudServices.MajorDictionaryService dictionaryService;
    private final CrudServices.MajorCatalogService majorService;
    private final CrudServices.MajorResearchDirectionService majorDirectionService;
    private final CrudServices.DepartmentService departmentService;
    private final CrudServices.FirstChoiceStatsService firstChoiceService;
    private final CrudServices.AdjustmentStatsService adjustmentService;
    private final CrudServices.RetestScoreStatsService retestStatsService;
    private final CrudServices.AdmissionListService admissionListService;
    private final CrudServices.RetestListService retestListService;
    private final CrudServices.EnrollmentPlanService enrollmentPlanService;
    private final CrudServices.MajorScoreLineService scoreLineService;
    private final CrudServices.SchoolService schoolService;

    public MajorApiController(
            CrudServices.MajorDictionaryService dictionaryService,
            CrudServices.MajorCatalogService majorService,
            CrudServices.MajorResearchDirectionService majorDirectionService,
            CrudServices.DepartmentService departmentService,
            CrudServices.FirstChoiceStatsService firstChoiceService,
            CrudServices.AdjustmentStatsService adjustmentService,
            CrudServices.RetestScoreStatsService retestStatsService,
            CrudServices.AdmissionListService admissionListService,
            CrudServices.RetestListService retestListService,
            CrudServices.EnrollmentPlanService enrollmentPlanService,
            CrudServices.MajorScoreLineService scoreLineService,
            CrudServices.SchoolService schoolService
    ) {
        this.dictionaryService = dictionaryService;
        this.majorService = majorService;
        this.majorDirectionService = majorDirectionService;
        this.departmentService = departmentService;
        this.firstChoiceService = firstChoiceService;
        this.adjustmentService = adjustmentService;
        this.retestStatsService = retestStatsService;
        this.admissionListService = admissionListService;
        this.retestListService = retestListService;
        this.enrollmentPlanService = enrollmentPlanService;
        this.scoreLineService = scoreLineService;
        this.schoolService = schoolService;
    }

    @GetMapping("/search")
    public ApiResponse<PageResult<Map<String, Object>>> search(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String majorCode
    ) {
        Set<Long> validSchoolIds = schoolService.list(new LambdaQueryWrapper<School>().eq(School::getEnabled, 1))
                .stream().map(School::getId).collect(Collectors.toSet());
        if (validSchoolIds.isEmpty()) {
            return ApiResponse.ok(new PageResult<>(List.of(), 0, page, size));
        }
        Map<Long, Long> schoolCountsByDictionary = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                        .eq(MajorCatalog::getEnabled, 1)
                        .isNotNull(MajorCatalog::getMajorDictionaryId)
                        .in(MajorCatalog::getSchoolId, validSchoolIds))
                .stream().collect(Collectors.groupingBy(MajorCatalog::getMajorDictionaryId, Collectors.mapping(MajorCatalog::getSchoolId, Collectors.collectingAndThen(Collectors.toSet(), set -> (long) set.size()))));
        Map<String, Long> schoolCountsByCode = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                        .eq(MajorCatalog::getEnabled, 1)
                        .in(MajorCatalog::getSchoolId, validSchoolIds))
                .stream().collect(Collectors.groupingBy(MajorCatalog::getMajorCode, Collectors.mapping(MajorCatalog::getSchoolId, Collectors.collectingAndThen(Collectors.toSet(), set -> (long) set.size()))));
        if (majorCode.isBlank()) {
            if (schoolCountsByDictionary.isEmpty()) {
                return ApiResponse.ok(new PageResult<>(List.of(), 0, page, size));
            }
            LambdaQueryWrapper<MajorDictionary> dictionaryWrapper = new LambdaQueryWrapper<MajorDictionary>()
                    .eq(MajorDictionary::getEnabled, 1)
                    .in(MajorDictionary::getId, schoolCountsByDictionary.keySet())
                    .orderByAsc(MajorDictionary::getMajorCode);
            if (!keyword.isBlank()) {
                dictionaryWrapper.and(q -> q.like(MajorDictionary::getMajorName, keyword).or().like(MajorDictionary::getMajorCode, keyword));
            }
            Page<MajorDictionary> result = dictionaryService.page(new Page<>(page, size), dictionaryWrapper);
            List<Map<String, Object>> records = result.getRecords().stream()
                    .map(dictionary -> dictionaryRow(dictionary, schoolCountsByDictionary.getOrDefault(dictionary.getId(), 0L)))
                    .toList();
            return ApiResponse.ok(new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize()));
        }
        LambdaQueryWrapper<MajorCatalog> wrapper = new LambdaQueryWrapper<MajorCatalog>()
                .eq(MajorCatalog::getEnabled, 1)
                .in(MajorCatalog::getSchoolId, validSchoolIds)
                .orderByAsc(MajorCatalog::getMajorCode);
        if (!keyword.isBlank()) {
            wrapper.and(q -> q.like(MajorCatalog::getMajorName, keyword).or().like(MajorCatalog::getMajorCode, keyword));
        }
        wrapper.likeRight(MajorCatalog::getMajorCode, majorCode);
        Page<MajorCatalog> result = majorService.page(new Page<>(page, size), wrapper);
        Map<Long, String> departments = departmentService.list().stream()
                .collect(Collectors.toMap(Department::getId, Department::getDeptName, (a, b) -> a));
        Map<Long, List<MajorResearchDirection>> directions = result.getRecords().isEmpty()
                ? Map.of()
                : majorDirectionService.list(new LambdaQueryWrapper<MajorResearchDirection>()
                        .eq(MajorResearchDirection::getEnabled, 1)
                        .in(MajorResearchDirection::getMajorCatalogId, result.getRecords().stream().map(MajorCatalog::getId).toList())
                        .orderByAsc(MajorResearchDirection::getSortOrder)
                        .orderByAsc(MajorResearchDirection::getId))
                .stream().collect(Collectors.groupingBy(MajorResearchDirection::getMajorCatalogId));
        List<Map<String, Object>> records = result.getRecords().stream().map(major -> {
            Map<String, Object> row = SchoolApiController.majorRow(major, departments.getOrDefault(major.getDeptId(), "招生学院"), null, directions.getOrDefault(major.getId(), List.of()));
            row.put("schoolCount", schoolCountsByCode.getOrDefault(major.getMajorCode(), 0L));
            return row;
        }).filter(row -> ((Number) row.getOrDefault("schoolCount", 0L)).longValue() > 0).toList();
        return ApiResponse.ok(new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @GetMapping("/admission-rankings")
    public ApiResponse<Map<String, Object>> admissionRankings(@RequestParam(defaultValue = "") String majorCode) {
        String code = majorCode == null ? "" : majorCode.trim();
        if (code.isBlank()) {
            return ApiResponse.ok(Maps.of(
                    "majorCode", code,
                    "majorName", "",
                    "rankedCount", 0,
                    "missingScoreCount", 0,
                    "records", List.of()
            ));
        }

        Map<Long, School> schools = schoolService.list(new LambdaQueryWrapper<School>().eq(School::getEnabled, 1))
                .stream().collect(Collectors.toMap(School::getId, school -> school, (a, b) -> a));
        if (schools.isEmpty()) {
            return ApiResponse.ok(Maps.of(
                    "majorCode", code,
                    "majorName", "",
                    "rankedCount", 0,
                    "missingScoreCount", 0,
                    "records", List.of()
            ));
        }

        LambdaQueryWrapper<MajorCatalog> wrapper = new LambdaQueryWrapper<MajorCatalog>()
                .eq(MajorCatalog::getEnabled, 1)
                .in(MajorCatalog::getSchoolId, schools.keySet());
        wrapper.and(q -> q.eq(MajorCatalog::getMajorCode, code).or().likeRight(MajorCatalog::getMajorCode, code));
        List<MajorCatalog> catalogs = majorService.list(wrapper);
        String prefixCode = rankingPrefixCode(code);
        if (catalogs.isEmpty() && !Objects.equals(prefixCode, code)) {
            catalogs = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                    .eq(MajorCatalog::getEnabled, 1)
                    .in(MajorCatalog::getSchoolId, schools.keySet())
                    .likeRight(MajorCatalog::getMajorCode, prefixCode));
        }
        if (catalogs.isEmpty()) {
            return ApiResponse.ok(Maps.of(
                    "majorCode", code,
                    "majorName", "",
                    "rankedCount", 0,
                    "missingScoreCount", 0,
                    "records", List.of()
            ));
        }

        Map<Long, MajorCatalog> latestBySchool = new HashMap<>();
        for (MajorCatalog catalog : catalogs) {
            MajorCatalog current = latestBySchool.get(catalog.getSchoolId());
            if (current == null || compareCatalogTime(catalog, current) > 0) {
                latestBySchool.put(catalog.getSchoolId(), catalog);
            }
        }

        List<Long> latestCatalogIds = latestBySchool.values().stream().map(MajorCatalog::getId).toList();
        Map<Long, List<AdmissionList>> admissionRows = admissionListService.list(new LambdaQueryWrapper<AdmissionList>()
                        .eq(AdmissionList::getEnabled, 1)
                        .in(AdmissionList::getMajorCatalogId, latestCatalogIds)
                        .isNotNull(AdmissionList::getPreliminaryScore))
                .stream()
                .filter(row -> hasPositiveScore(row.getPreliminaryScore()))
                .collect(Collectors.groupingBy(AdmissionList::getMajorCatalogId));

        List<Map<String, Object>> records = new ArrayList<>();
        int missingScoreCount = 0;
        String majorName = "";
        for (MajorCatalog catalog : latestBySchool.values()) {
            if (majorName.isBlank() && catalog.getMajorName() != null) {
                majorName = catalog.getMajorName();
            }
            List<BigDecimal> scores = admissionRows.getOrDefault(catalog.getId(), List.of())
                    .stream().map(AdmissionList::getPreliminaryScore).filter(MajorApiController::hasPositiveScore).toList();
            if (scores.isEmpty()) {
                missingScoreCount++;
                continue;
            }
            School school = schools.get(catalog.getSchoolId());
            records.add(Maps.of(
                    "rank", 0,
                    "schoolId", catalog.getSchoolId(),
                    "schoolName", school == null ? "" : school.getSchoolName(),
                    "region", school == null ? "" : school.getRegion(),
                    "levelTags", school == null ? "" : school.getLevelTags(),
                    "majorCatalogId", catalog.getId(),
                    "majorCode", catalog.getMajorCode(),
                    "majorName", catalog.getMajorName(),
                    "year", catalog.getYear(),
                    "medianScore", medianScore(scores),
                    "avgScore", avgScore(scores),
                    "minScore", minScore(scores),
                    "maxScore", maxScore(scores),
                    "admissionCount", scores.size()
            ));
        }
        records.sort((a, b) -> {
            BigDecimal left = (BigDecimal) a.get("medianScore");
            BigDecimal right = (BigDecimal) b.get("medianScore");
            int byScore = right.compareTo(left);
            if (byScore != 0) {
                return byScore;
            }
            return String.valueOf(a.get("schoolName")).compareTo(String.valueOf(b.get("schoolName")));
        });
        for (int i = 0; i < records.size(); i++) {
            records.get(i).put("rank", i + 1);
        }

        return ApiResponse.ok(Maps.of(
                "majorCode", code,
                "majorName", majorName,
                "rankedCount", records.size(),
                "missingScoreCount", missingScoreCount,
                "records", records
        ));
    }

    private Map<String, Object> dictionaryRow(MajorDictionary dictionary, Long schoolCount) {
        return Maps.of(
                "id", dictionary.getId(),
                "majorDictionaryId", dictionary.getId(),
                "majorCode", dictionary.getMajorCode(),
                "majorName", dictionary.getMajorName(),
                "degreeType", dictionary.getDegreeType(),
                "categoryCode", dictionary.getCategoryCode(),
                "schoolCount", schoolCount,
                "enrollmentNum", 0
        );
    }

    @GetMapping("/{id}/exam-info")
    public ApiResponse<Map<String, Object>> examInfo(
            @PathVariable Long id,
            @RequestParam(required = false) Long directionId
    ) {
        MajorCatalog major = majorService.getById(id);
        MajorResearchDirection direction = selectDirection(id, directionId);
        Long selectedDirectionId = direction == null ? null : direction.getId();
        List<EnrollmentPlan> plans = enrollmentPlanService.list(new LambdaQueryWrapper<EnrollmentPlan>()
                .eq(EnrollmentPlan::getEnabled, 1)
                .eq(EnrollmentPlan::getMajorCatalogId, id)
                .eq(selectedDirectionId != null, EnrollmentPlan::getResearchDirectionId, selectedDirectionId)
                .orderByDesc(EnrollmentPlan::getYear));
        List<MajorScoreLine> scoreLines = scoreLineService.list(new LambdaQueryWrapper<MajorScoreLine>()
                .eq(MajorScoreLine::getEnabled, 1)
                        .eq(MajorScoreLine::getMajorCatalogId, id)
                        .eq(selectedDirectionId != null, MajorScoreLine::getResearchDirectionId, selectedDirectionId)
                        .orderByDesc(MajorScoreLine::getYear)
                        .orderByDesc(MajorScoreLine::getUpdateTime)
                        .orderByDesc(MajorScoreLine::getId));
        MajorScoreLine currentScoreLine = scoreLines.isEmpty() ? null : scoreLines.get(0);
        EnrollmentPlan currentPlan = major == null ? (plans.isEmpty() ? null : plans.get(0)) : SchoolApiController.selectCurrentPlan(major, plans);
        FirstChoiceStats firstChoice = firstChoiceService.getOne(new LambdaQueryWrapper<FirstChoiceStats>().eq(FirstChoiceStats::getMajorCatalogId, id).eq(selectedDirectionId != null, FirstChoiceStats::getResearchDirectionId, selectedDirectionId).last("limit 1"));
        AdjustmentStats adjustment = adjustmentService.getOne(new LambdaQueryWrapper<AdjustmentStats>().eq(AdjustmentStats::getMajorCatalogId, id).eq(selectedDirectionId != null, AdjustmentStats::getResearchDirectionId, selectedDirectionId).last("limit 1"));
        RetestScoreStats retest = retestStatsService.getOne(new LambdaQueryWrapper<RetestScoreStats>().eq(RetestScoreStats::getMajorCatalogId, id).eq(selectedDirectionId != null, RetestScoreStats::getResearchDirectionId, selectedDirectionId).last("limit 1"));
        List<AdmissionList> admissionRows = admissionListService.list(new LambdaQueryWrapper<AdmissionList>().eq(AdmissionList::getEnabled, 1).eq(AdmissionList::getMajorCatalogId, id).eq(selectedDirectionId != null, AdmissionList::getResearchDirectionId, selectedDirectionId).orderByDesc(AdmissionList::getPreliminaryScore));
        List<RetestList> retestRows = retestListService.list(new LambdaQueryWrapper<RetestList>().eq(RetestList::getEnabled, 1).eq(RetestList::getMajorCatalogId, id).eq(selectedDirectionId != null, RetestList::getResearchDirectionId, selectedDirectionId).orderByDesc(RetestList::getPreliminaryScore));
        return ApiResponse.ok(Maps.of(
                "majorCatalogId", id,
                "researchDirectionId", selectedDirectionId,
                "direction", direction == null ? Maps.of() : SchoolApiController.directionRow(direction),
                "currentPlan", currentPlan == null ? Maps.of() : SchoolApiController.planRow(currentPlan),
                "enrollmentPlans", plans.stream().map(SchoolApiController::planRow).toList(),
                "scoreLine", currentScoreLine == null ? Maps.of() : scoreLineRow(currentScoreLine),
                "scoreLines", scoreLines.stream().map(MajorApiController::scoreLineRow).toList(),
                "firstChoice", firstChoiceRow(firstChoice, admissionRows),
                "adjustment", adjustment == null ? Maps.of() : Maps.of(
                        "admissionNum", adjustment.getAdjAdmissionNum(),
                        "maxScore", adjustment.getAdjMaxScore(),
                        "minScore", adjustment.getAdjMinScore(),
                        "avgScore", adjustment.getAdjAvgScore(),
                        "remarks", adjustment.getRemarks()
                ),
                "retest", retestRow(retest, retestRows),
                "admissionCount", admissionRows.size(),
                "retestCount", retestRows.size(),
                "admissionSamples", admissionRows,
                "retestSamples", retestRows
        ));
    }

    private Map<String, Object> firstChoiceRow(FirstChoiceStats firstChoice, List<AdmissionList> rows) {
        if (rows.isEmpty() && firstChoice == null) {
            return Maps.of();
        }
        List<BigDecimal> scores = rows.stream()
                .map(AdmissionList::getPreliminaryScore)
                .filter(MajorApiController::hasPositiveScore)
                .toList();
        return Maps.of(
                "applyCount", firstChoice == null ? null : firstChoice.getApplyCount(),
                "firstChoiceNum", rows.isEmpty() ? (firstChoice == null ? null : firstChoice.getFirstChoiceNum()) : rows.size(),
                "adjustmentNum", firstChoice == null ? null : firstChoice.getAdjustmentNum(),
                "maxScore", scores.isEmpty() ? (firstChoice == null ? null : firstChoice.getMaxScore()) : maxScore(scores),
                "minScore", scores.isEmpty() ? (firstChoice == null ? null : firstChoice.getMinScore()) : minScore(scores),
                "avgScore", scores.isEmpty() ? (firstChoice == null ? null : firstChoice.getAvgScore()) : avgScore(scores),
                "remarks", firstChoice == null ? null : firstChoice.getRemarks()
        );
    }

    private Map<String, Object> retestRow(RetestScoreStats retest, List<RetestList> rows) {
        if (rows.isEmpty() && retest == null) {
            return Maps.of();
        }
        List<BigDecimal> scores = rows.stream()
                .map(RetestList::getPreliminaryScore)
                .filter(MajorApiController::hasPositiveScore)
                .toList();
        return Maps.of(
                "peopleCount", rows.isEmpty() ? (retest == null ? null : retest.getRetestPeopleCount()) : rows.size(),
                "maxScore", scores.isEmpty() ? (retest == null ? null : retest.getMaxScore()) : maxScore(scores),
                "minScore", scores.isEmpty() ? (retest == null ? null : retest.getMinScore()) : minScore(scores),
                "remarks", retest == null ? null : retest.getRemarks()
        );
    }

    private static boolean hasPositiveScore(BigDecimal score) {
        return score != null && score.compareTo(BigDecimal.ZERO) > 0;
    }

    private static BigDecimal maxScore(List<BigDecimal> scores) {
        return scores.stream().max(BigDecimal::compareTo).orElse(null);
    }

    private static BigDecimal minScore(List<BigDecimal> scores) {
        return scores.stream().min(BigDecimal::compareTo).orElse(null);
    }

    private static BigDecimal avgScore(List<BigDecimal> scores) {
        if (scores.isEmpty()) {
            return null;
        }
        BigDecimal total = scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    private static BigDecimal medianScore(List<BigDecimal> scores) {
        if (scores.isEmpty()) {
            return null;
        }
        List<BigDecimal> sorted = scores.stream().sorted().toList();
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 1) {
            return sorted.get(middle).stripTrailingZeros();
        }
        return sorted.get(middle - 1).add(sorted.get(middle)).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    private static String rankingPrefixCode(String code) {
        return code.length() == 6 && code.endsWith("00") ? code.substring(0, 4) : code;
    }

    private static int compareCatalogTime(MajorCatalog left, MajorCatalog right) {
        int yearCompare = Integer.compare(left.getYear() == null ? 0 : left.getYear(), right.getYear() == null ? 0 : right.getYear());
        if (yearCompare != 0) {
            return yearCompare;
        }
        return Long.compare(left.getId() == null ? 0L : left.getId(), right.getId() == null ? 0L : right.getId());
    }

    public static Map<String, Object> scoreLineRow(MajorScoreLine scoreLine) {
        return Maps.of(
                "id", scoreLine.getId(),
                "schoolId", scoreLine.getSchoolId(),
                "deptId", scoreLine.getDeptId(),
                "majorCatalogId", scoreLine.getMajorCatalogId(),
                "researchDirectionId", scoreLine.getResearchDirectionId(),
                "year", scoreLine.getYear(),
                "totalScore", scoreLine.getTotalScore(),
                "politicsScore", scoreLine.getPoliticsScore(),
                "foreignLangScore", scoreLine.getForeignLangScore(),
                "majorSubject1Score", scoreLine.getMajorSubject1Score(),
                "majorSubject2Score", scoreLine.getMajorSubject2Score(),
                "scoreType", scoreLine.getScoreType(),
                "remarks", scoreLine.getRemarks()
        );
    }

    private MajorResearchDirection selectDirection(Long majorCatalogId, Long directionId) {
        if (directionId != null) {
            MajorResearchDirection direction = majorDirectionService.getById(directionId);
            if (direction != null && Objects.equals(direction.getMajorCatalogId(), majorCatalogId)) {
                return direction;
            }
        }
        return majorDirectionService.getOne(new LambdaQueryWrapper<MajorResearchDirection>()
                .eq(MajorResearchDirection::getEnabled, 1)
                .eq(MajorResearchDirection::getMajorCatalogId, majorCatalogId)
                .orderByAsc(MajorResearchDirection::getSortOrder)
                .orderByAsc(MajorResearchDirection::getId)
                .last("limit 1"));
    }
}
