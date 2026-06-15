package com.kyzx.examscopebackend.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.common.Maps;
import com.kyzx.examscopebackend.entity.AdjustmentNotice;
import com.kyzx.examscopebackend.entity.AdmissionList;
import com.kyzx.examscopebackend.entity.MajorCatalog;
import com.kyzx.examscopebackend.entity.MajorScoreLine;
import com.kyzx.examscopebackend.entity.School;
import com.kyzx.examscopebackend.service.CrudServices;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {
    private final CrudServices.SchoolService schoolService;
    private final CrudServices.MajorCatalogService majorService;
    private final CrudServices.AdjustmentNoticeService adjustmentNoticeService;
    private final CrudServices.AppUserService appUserService;
    private final CrudServices.MajorScoreLineService scoreLineService;
    private final CrudServices.AdmissionListService admissionListService;

    public AdminDashboardController(
            CrudServices.SchoolService schoolService,
            CrudServices.MajorCatalogService majorService,
            CrudServices.AdjustmentNoticeService adjustmentNoticeService,
            CrudServices.AppUserService appUserService,
            CrudServices.MajorScoreLineService scoreLineService,
            CrudServices.AdmissionListService admissionListService
    ) {
        this.schoolService = schoolService;
        this.majorService = majorService;
        this.adjustmentNoticeService = adjustmentNoticeService;
        this.appUserService = appUserService;
        this.scoreLineService = scoreLineService;
        this.admissionListService = admissionListService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> dashboard() {
        return ApiResponse.ok(Maps.of(
                "schoolCount", schoolService.count(new LambdaQueryWrapper<School>().eq(School::getEnabled, 1)),
                "majorCount", majorService.count(new LambdaQueryWrapper<MajorCatalog>().eq(MajorCatalog::getEnabled, 1)),
                "adjustmentCount", adjustmentNoticeService.count(new LambdaQueryWrapper<AdjustmentNotice>().eq(AdjustmentNotice::getEnabled, 1)),
                "userCount", appUserService.count(),
                "health", "online",
                "schoolRegionStats", schoolRegionStats(),
                "majorYearStats", majorYearStats(),
                "studyTypeStats", studyTypeStats(),
                "adjustmentPublishStats", adjustmentPublishStats(),
                "scoreLineTrend", scoreLineTrend(),
                "admissionScoreBuckets", admissionScoreBuckets()
        ));
    }

    private List<Map<String, Object>> schoolRegionStats() {
        Map<String, Long> counts = schoolService.list(new LambdaQueryWrapper<School>().eq(School::getEnabled, 1))
                .stream()
                .collect(Collectors.groupingBy(school -> label(school.getRegion()), Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(this::compareCountDesc)
                .map(entry -> statRow(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<Map<String, Object>> majorYearStats() {
        Map<Integer, Long> counts = majorService.list(new LambdaQueryWrapper<MajorCatalog>().eq(MajorCatalog::getEnabled, 1))
                .stream()
                .filter(major -> major.getYear() != null)
                .collect(Collectors.groupingBy(MajorCatalog::getYear, Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> statRow(String.valueOf(entry.getKey()), entry.getValue()))
                .toList();
    }

    private List<Map<String, Object>> studyTypeStats() {
        Map<String, Long> counts = majorService.list(new LambdaQueryWrapper<MajorCatalog>().eq(MajorCatalog::getEnabled, 1))
                .stream()
                .collect(Collectors.groupingBy(major -> label(major.getStudyType()), Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(this::compareCountDesc)
                .map(entry -> statRow(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<Map<String, Object>> adjustmentPublishStats() {
        Map<String, Long> counts = adjustmentNoticeService.list(new LambdaQueryWrapper<AdjustmentNotice>().eq(AdjustmentNotice::getEnabled, 1))
                .stream()
                .collect(Collectors.groupingBy(notice -> Objects.equals(notice.getPublished(), 1) ? "已发布" : "未发布", Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> statRow(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<Map<String, Object>> scoreLineTrend() {
        Map<Long, MajorCatalog> majors = majorCatalogMap();
        Map<Integer, List<MajorScoreLine>> groups = scoreLineService.list(new LambdaQueryWrapper<MajorScoreLine>().eq(MajorScoreLine::getEnabled, 1))
                .stream()
                .filter(line -> line.getYear() != null && line.getTotalScore() != null)
                .collect(Collectors.groupingBy(MajorScoreLine::getYear));
        return groups.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> Maps.of(
                        "name", String.valueOf(entry.getKey()),
                        "value", average(scoreLineScores(entry.getValue())),
                        "majors", topScoreLineMajors(entry.getValue(), majors)
                ))
                .toList();
    }

    private List<Map<String, Object>> admissionScoreBuckets() {
        Map<Long, MajorCatalog> majors = majorCatalogMap();
        List<AdmissionList> rows = admissionListService.list(new LambdaQueryWrapper<AdmissionList>().eq(AdmissionList::getEnabled, 1))
                .stream()
                .filter(row -> row.getPreliminaryScore() != null)
                .toList();
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<String, List<AdmissionList>> buckets = new LinkedHashMap<>();
        buckets.put("<300", new ArrayList<>());
        buckets.put("300-329", new ArrayList<>());
        buckets.put("330-359", new ArrayList<>());
        buckets.put("360-389", new ArrayList<>());
        buckets.put("390+", new ArrayList<>());
        rows.forEach(row -> buckets.get(scoreBucket(row.getPreliminaryScore())).add(row));
        return buckets.entrySet().stream()
                .map(entry -> Maps.of(
                        "name", entry.getKey(),
                        "value", entry.getValue().size(),
                        "majors", topAdmissionMajors(entry.getValue(), majors)
                ))
                .toList();
    }

    private List<Map<String, Object>> topScoreLineMajors(List<MajorScoreLine> sourceRows, Map<Long, MajorCatalog> majors) {
        Map<Long, List<MajorScoreLine>> groups = sourceRows.stream()
                .collect(Collectors.groupingBy(line -> majorKey(line.getMajorCatalogId(), majors)));
        return groups.entrySet().stream()
                .sorted((left, right) -> average(scoreLineScores(right.getValue())).compareTo(average(scoreLineScores(left.getValue()))))
                .limit(3)
                .map(entry -> {
                    MajorCatalog major = majors.get(entry.getKey());
                    List<MajorScoreLine> rows = entry.getValue();
                    Integer latestYear = rows.stream()
                            .map(MajorScoreLine::getYear)
                            .filter(Objects::nonNull)
                            .max(Comparator.naturalOrder())
                            .orElse(null);
                    return Maps.of(
                            "majorCode", majorCode(major),
                            "majorName", majorName(major),
                            "name", majorLabel(major),
                            "year", latestYear,
                            "avgScoreLine", average(scoreLineScores(rows)),
                            "sampleCount", rows.size()
                    );
                })
                .toList();
    }

    private List<Map<String, Object>> topAdmissionMajors(List<AdmissionList> sourceRows, Map<Long, MajorCatalog> majors) {
        if (sourceRows.isEmpty()) {
            return List.of();
        }
        Map<Long, List<AdmissionList>> groups = sourceRows.stream()
                .collect(Collectors.groupingBy(row -> majorKey(row.getMajorCatalogId(), majors)));
        return groups.entrySet().stream()
                .sorted((left, right) -> average(admissionScores(right.getValue())).compareTo(average(admissionScores(left.getValue()))))
                .limit(3)
                .map(entry -> {
                    MajorCatalog major = majors.get(entry.getKey());
                    List<BigDecimal> scores = admissionScores(entry.getValue());
                    return Maps.of(
                            "majorCode", majorCode(major),
                            "majorName", majorName(major),
                            "name", majorLabel(major),
                            "avgScore", average(scores),
                            "minScore", scores.stream().min(Comparator.naturalOrder()).orElse(null),
                            "maxScore", scores.stream().max(Comparator.naturalOrder()).orElse(null),
                            "sampleCount", scores.size()
                    );
                })
                .toList();
    }

    private Map<String, Object> statRow(String name, Object value) {
        return Maps.of("name", name, "value", value);
    }

    private String label(String value) {
        return value == null || value.isBlank() ? "未填写" : value;
    }

    private int compareCountDesc(Map.Entry<String, Long> left, Map.Entry<String, Long> right) {
        int countCompare = Long.compare(right.getValue(), left.getValue());
        return countCompare != 0 ? countCompare : left.getKey().compareTo(right.getKey());
    }

    private BigDecimal average(List<BigDecimal> values) {
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal total = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(values.size()), 1, RoundingMode.HALF_UP);
    }

    private List<BigDecimal> scoreLineScores(List<MajorScoreLine> rows) {
        return rows.stream()
                .map(MajorScoreLine::getTotalScore)
                .filter(Objects::nonNull)
                .toList();
    }

    private List<BigDecimal> admissionScores(List<AdmissionList> rows) {
        return rows.stream()
                .map(AdmissionList::getPreliminaryScore)
                .filter(Objects::nonNull)
                .toList();
    }

    private Map<Long, MajorCatalog> majorCatalogMap() {
        return majorService.list(new LambdaQueryWrapper<MajorCatalog>().eq(MajorCatalog::getEnabled, 1))
                .stream()
                .collect(Collectors.toMap(MajorCatalog::getId, major -> major, (left, right) -> left));
    }

    private Long majorKey(Long majorCatalogId, Map<Long, MajorCatalog> majors) {
        return majorCatalogId != null && majors.containsKey(majorCatalogId) ? majorCatalogId : -1L;
    }

    private String majorCode(MajorCatalog major) {
        return major == null || major.getMajorCode() == null || major.getMajorCode().isBlank() ? "" : major.getMajorCode();
    }

    private String majorName(MajorCatalog major) {
        return major == null || major.getMajorName() == null || major.getMajorName().isBlank() ? "未关联专业" : major.getMajorName();
    }

    private String majorLabel(MajorCatalog major) {
        String code = majorCode(major);
        String name = majorName(major);
        return code.isBlank() ? name : code + " " + name;
    }

    private String scoreBucket(BigDecimal score) {
        int value = score.intValue();
        if (value < 300) {
            return "<300";
        }
        if (value < 330) {
            return "300-329";
        }
        if (value < 360) {
            return "330-359";
        }
        if (value < 390) {
            return "360-389";
        }
        return "390+";
    }
}
