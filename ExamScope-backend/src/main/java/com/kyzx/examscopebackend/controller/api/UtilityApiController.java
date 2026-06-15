package com.kyzx.examscopebackend.controller.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.common.Maps;
import com.kyzx.examscopebackend.entity.AdmissionList;
import com.kyzx.examscopebackend.entity.EnrollmentPlan;
import com.kyzx.examscopebackend.entity.FirstChoiceStats;
import com.kyzx.examscopebackend.entity.MajorCatalog;
import com.kyzx.examscopebackend.entity.MajorScoreLine;
import com.kyzx.examscopebackend.entity.RetestList;
import com.kyzx.examscopebackend.entity.RetestScoreStats;
import com.kyzx.examscopebackend.entity.School;
import com.kyzx.examscopebackend.service.CrudServices;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api")
public class UtilityApiController {
    private static final Pattern MAJOR_CODE_PATTERN = Pattern.compile("(?<!\\d)(0\\d{3,5}|1\\d{3,5})(?!\\d)");
    private static final int SAMPLE_LIMIT = 120;

    private final CrudServices.SchoolService schoolService;
    private final CrudServices.MajorCatalogService majorService;
    private final CrudServices.MajorScoreLineService scoreLineService;
    private final CrudServices.AdmissionListService admissionListService;
    private final CrudServices.RetestListService retestListService;
    private final CrudServices.EnrollmentPlanService enrollmentPlanService;
    private final CrudServices.FirstChoiceStatsService firstChoiceStatsService;
    private final CrudServices.RetestScoreStatsService retestScoreStatsService;

    public UtilityApiController(
            CrudServices.SchoolService schoolService,
            CrudServices.MajorCatalogService majorService,
            CrudServices.MajorScoreLineService scoreLineService,
            CrudServices.AdmissionListService admissionListService,
            CrudServices.RetestListService retestListService,
            CrudServices.EnrollmentPlanService enrollmentPlanService,
            CrudServices.FirstChoiceStatsService firstChoiceStatsService,
            CrudServices.RetestScoreStatsService retestScoreStatsService
    ) {
        this.schoolService = schoolService;
        this.majorService = majorService;
        this.scoreLineService = scoreLineService;
        this.admissionListService = admissionListService;
        this.retestListService = retestListService;
        this.enrollmentPlanService = enrollmentPlanService;
        this.firstChoiceStatsService = firstChoiceStatsService;
        this.retestScoreStatsService = retestScoreStatsService;
    }

    @PostMapping("/compare/schools")
    public ApiResponse<Map<String, Object>> compareSchools(@RequestBody Map<String, Object> request) {
        return ApiResponse.ok(Maps.of(
                "items", request.get("schoolIds"),
                "message", "对比维度已接入，详细雷达图可在后续扩展。"
        ));
    }

    @PostMapping("/evaluations")
    public ApiResponse<Map<String, Object>> evaluate(@RequestBody Map<String, Object> request) {
        int total = number(request.get("politics"))
                + number(request.get("english"))
                + number(request.get("math"))
                + number(request.get("major"));
        ExamScores examScores = new ExamScores(
                number(request.get("politics")),
                number(request.get("english")),
                number(request.get("math")),
                number(request.get("major"))
        );
        String target = stringValue(request.get("target"));

        School school = matchSchool(target).orElse(null);
        if (school == null) {
            return ApiResponse.ok(noPreciseEvaluation(total, null, null, "系统暂未匹配到目标院校，已停止跨院校专业匹配，避免把其他学校的专业数据误作为当前目标。请检查院校名称是否已在后台维护。"));
        }
        MajorCatalog major = matchMajor(target, school).orElse(null);
        if (school == null || major == null) {
            return ApiResponse.ok(noPreciseEvaluation(total, school, major, "系统暂未匹配到该院校/专业的精确数据，请检查目标名称或先在后台维护专业目录。"));
        }

        List<MajorScoreLine> scoreLines = scoreLineService.list(new LambdaQueryWrapper<MajorScoreLine>()
                .eq(MajorScoreLine::getEnabled, 1)
                .eq(MajorScoreLine::getMajorCatalogId, major.getId())
                .orderByDesc(MajorScoreLine::getYear)
                .orderByDesc(MajorScoreLine::getUpdateTime)
                .orderByDesc(MajorScoreLine::getId));
        List<AdmissionList> admissions = admissionListService.list(new LambdaQueryWrapper<AdmissionList>()
                .eq(AdmissionList::getEnabled, 1)
                .eq(AdmissionList::getMajorCatalogId, major.getId())
                .orderByDesc(AdmissionList::getPreliminaryScore)
                .last("limit " + SAMPLE_LIMIT));
        List<RetestList> retests = retestListService.list(new LambdaQueryWrapper<RetestList>()
                .eq(RetestList::getEnabled, 1)
                .eq(RetestList::getMajorCatalogId, major.getId())
                .orderByDesc(RetestList::getPreliminaryScore)
                .last("limit " + SAMPLE_LIMIT));
        List<EnrollmentPlan> plans = enrollmentPlanService.list(new LambdaQueryWrapper<EnrollmentPlan>()
                .eq(EnrollmentPlan::getEnabled, 1)
                .eq(EnrollmentPlan::getMajorCatalogId, major.getId())
                .orderByDesc(EnrollmentPlan::getYear));
        FirstChoiceStats firstChoice = firstChoiceStatsService.getOne(new LambdaQueryWrapper<FirstChoiceStats>()
                .eq(FirstChoiceStats::getEnabled, 1)
                .eq(FirstChoiceStats::getMajorCatalogId, major.getId())
                .last("limit 1"));
        RetestScoreStats retestStats = retestScoreStatsService.getOne(new LambdaQueryWrapper<RetestScoreStats>()
                .eq(RetestScoreStats::getEnabled, 1)
                .eq(RetestScoreStats::getMajorCatalogId, major.getId())
                .last("limit 1"));

        ScoreSummary admissionSummary = summarize(admissions.stream()
                .map(AdmissionList::getPreliminaryScore)
                .filter(this::positive)
                .toList());
        ScoreSummary retestSummary = summarize(retests.stream()
                .map(RetestList::getPreliminaryScore)
                .filter(this::positive)
                .toList());
        MajorScoreLine latestScoreLine = scoreLines.stream()
                .filter(line -> positive(line.getTotalScore()))
                .findFirst()
                .orElse(null);
        if (!hasEvaluationData(admissionSummary, retestSummary, latestScoreLine, firstChoice, retestStats)) {
            return ApiResponse.ok(noPreciseEvaluation(total, school, major, "系统已匹配到目标院校/专业，但暂未收录复试线、拟录取分数或有效分数统计，无法生成可靠概率。"));
        }

        EvaluationResult result = calculateChance(examScores, total, admissionSummary, retestSummary, latestScoreLine, firstChoice, retestStats, plans);
        List<String> suggestions = buildSuggestions(examScores, total, result, admissionSummary, latestScoreLine, firstChoice, plans);
        List<Map<String, Object>> sources = buildSources(scoreLines, admissionSummary, retestSummary, plans, firstChoice, retestStats);
        String summary = buildSummary(examScores, total, school, major, result, admissionSummary, latestScoreLine, firstChoice, plans);

        return ApiResponse.ok(Maps.of(
                "totalScore", total,
                "chancePercent", result.chancePercent(),
                "riskLabel", result.riskLabel(),
                "summary", summary,
                "suggestions", suggestions,
                "matchedSchool", schoolRow(school),
                "matchedMajor", majorRow(major),
                "sources", sources,
                "fallback", false,
                "fallbackReason", ""
        ));
    }

    private EvaluationResult calculateChance(
            ExamScores examScores,
            int total,
            ScoreSummary admissions,
            ScoreSummary retests,
            MajorScoreLine latestScoreLine,
            FirstChoiceStats firstChoice,
            RetestScoreStats retestStats,
            List<EnrollmentPlan> plans
    ) {
        int chance = 55;
        List<String> reasons = new ArrayList<>();
        BigDecimal totalScore = BigDecimal.valueOf(total);
        List<String> failedSubjectLines = subjectLineFailures(examScores, latestScoreLine);
        StringBuilder builder = new StringBuilder();
        if (!failedSubjectLines.isEmpty()) {
            builder.append(" 但存在单科未达到复试线：")
                    .append(String.join("、", failedSubjectLines))
                    .append("。按考研复试线规则，任一单科不过线通常无法进入复试，因此上岸概率已按极高风险处理。");
        }
        if (admissions.count() > 0) {
            if (compare(totalScore, admissions.avg()) >= 0) {
                chance = 78;
                reasons.add("总分达到或超过拟录取样本平均分");
            } else if (compare(totalScore, admissions.min()) >= 0) {
                chance = 62;
                reasons.add("总分达到拟录取样本低分段，但低于平均分");
            } else {
                chance = 38;
                reasons.add("总分低于拟录取样本最低分");
            }
            if (compare(totalScore, admissions.max()) >= 0) {
                chance += 8;
                reasons.add("总分接近或超过样本高分段");
            }
        } else if (retests.count() > 0) {
            if (compare(totalScore, retests.avg()) >= 0) {
                chance = 68;
                reasons.add("总分达到复试名单样本平均分");
            } else if (compare(totalScore, retests.min()) >= 0) {
                chance = 52;
                reasons.add("总分达到复试名单低分段");
            } else {
                chance = 35;
                reasons.add("总分低于复试名单最低分");
            }
        } else if (firstChoice != null && positive(firstChoice.getAvgScore())) {
            if (compare(totalScore, firstChoice.getAvgScore()) >= 0) {
                chance = 68;
                reasons.add("总分达到一志愿统计平均分");
            } else if (compare(totalScore, firstChoice.getMinScore()) >= 0) {
                chance = 52;
                reasons.add("总分达到一志愿统计低分段");
            } else {
                chance = 35;
                reasons.add("总分低于一志愿统计最低分");
            }
        } else if (retestStats != null && positive(retestStats.getMaxScore())) {
            if (compare(totalScore, retestStats.getMaxScore()) >= 0) {
                chance = 70;
                reasons.add("总分达到复试统计高分段");
            } else if (compare(totalScore, retestStats.getMinScore()) >= 0) {
                chance = 50;
                reasons.add("总分处于复试统计区间内");
            } else {
                chance = 34;
                reasons.add("总分低于复试统计最低分");
            }
        }

        if (latestScoreLine != null && positive(latestScoreLine.getTotalScore())) {
            int delta = BigDecimal.valueOf(total).subtract(latestScoreLine.getTotalScore()).intValue();
            if (delta < 0) {
                chance = Math.min(chance, 25);
                reasons.add("总分低于最新复试线");
            } else if (delta < 10) {
                chance -= 10;
                reasons.add("总分仅略高于最新复试线");
            } else if (delta >= 30) {
                chance += 8;
                reasons.add("总分高出最新复试线较多");
            }
        }
        boolean hasSubjectFailure = !failedSubjectLines.isEmpty();
        if (hasSubjectFailure) {
            chance = BigDecimal.valueOf(total).compareTo(latestScoreLine.getTotalScore()) < 0 ? 0 : Math.min(chance, 5);
            reasons.add("存在单科未达到复试线：" + String.join("、", failedSubjectLines));
        }

        EnrollmentPlan latestPlan = plans.isEmpty() ? null : plans.get(0);
        if (latestPlan != null && latestPlan.getUnifiedExamNum() != null) {
            if (latestPlan.getUnifiedExamNum() <= 5) {
                chance -= 8;
                reasons.add("统考招生名额较少");
            } else if (latestPlan.getUnifiedExamNum() >= 30) {
                chance += 4;
                reasons.add("统考招生名额相对充足");
            }
        }
        if (firstChoice != null && firstChoice.getApplyCount() != null && latestPlan != null && latestPlan.getUnifiedExamNum() != null && latestPlan.getUnifiedExamNum() > 0) {
            BigDecimal ratio = BigDecimal.valueOf(firstChoice.getApplyCount())
                    .divide(BigDecimal.valueOf(latestPlan.getUnifiedExamNum()), 2, RoundingMode.HALF_UP);
            if (ratio.compareTo(BigDecimal.valueOf(8)) >= 0) {
                chance -= 10;
                reasons.add("一志愿报考热度较高");
            } else if (ratio.compareTo(BigDecimal.valueOf(3)) <= 0) {
                chance += 4;
                reasons.add("一志愿竞争压力相对可控");
            }
        }

        if (hasSubjectFailure) {
            chance = BigDecimal.valueOf(total).compareTo(latestScoreLine.getTotalScore()) < 0 ? 0 : Math.min(chance, 5);
        }
        chance = Math.max(hasSubjectFailure ? 0 : 5, Math.min(95, chance));
        String risk = chance >= 80 ? "较稳" : (chance >= 60 ? "可冲" : "风险较高");
        return new EvaluationResult(chance, risk, reasons);
    }

    private List<String> buildSuggestions(
            ExamScores examScores,
            int total,
            EvaluationResult result,
            ScoreSummary admissions,
            MajorScoreLine latestScoreLine,
            FirstChoiceStats firstChoice,
            List<EnrollmentPlan> plans
    ) {
        List<String> suggestions = new ArrayList<>();
        List<String> failedSubjectLines = subjectLineFailures(examScores, latestScoreLine);
        if (!failedSubjectLines.isEmpty()) {
            suggestions.add("存在单科未达到复试线：" + String.join("、", failedSubjectLines) + "。按复试线规则，任一单科不过线通常无法进入复试，应优先补齐该科分数。");
        }
        if (latestScoreLine != null && positive(latestScoreLine.getTotalScore()) && BigDecimal.valueOf(total).compareTo(latestScoreLine.getTotalScore()) < 0) {
            suggestions.add("当前总分低于最新复试线，应优先考虑更稳妥院校或补充调剂备选。");
        }
        if (admissions.count() > 0 && compare(BigDecimal.valueOf(total), admissions.avg()) < 0) {
            suggestions.add("总分低于拟录取平均分，建议重点提升薄弱科目，并准备 2-3 所同层次备选院校。");
        }
        EnrollmentPlan latestPlan = plans.isEmpty() ? null : plans.get(0);
        if (latestPlan != null && latestPlan.getUnifiedExamNum() != null && latestPlan.getUnifiedExamNum() <= 5) {
            suggestions.add("统考名额较少，建议同步关注招生人数更稳定的院校。");
        }
        if (firstChoice != null && firstChoice.getApplyCount() != null) {
            suggestions.add("结合一志愿人数和复试线波动继续观察竞争强度，最终以学校研究生院官网为准。");
        }
        if (suggestions.isEmpty()) {
            suggestions.add(result.chancePercent() >= 60 ? "当前分数具备一定竞争力，建议继续对比近年拟录取分数和招生计划。" : "建议降低目标梯度，并准备更稳妥的备选院校。");
        }
        return suggestions;
    }

    private String buildSummary(
            ExamScores examScores,
            int total,
            School school,
            MajorCatalog major,
            EvaluationResult result,
            ScoreSummary admissions,
            MajorScoreLine latestScoreLine,
            FirstChoiceStats firstChoice,
            List<EnrollmentPlan> plans
    ) {
        StringBuilder builder = new StringBuilder();
        builder.append("根据系统收录的 ")
                .append(school.getSchoolName())
                .append(" ")
                .append(major.getMajorCode())
                .append(" ")
                .append(major.getMajorName())
                .append(" 数据，你的预估总分为 ")
                .append(total)
                .append("，当前评估为“")
                .append(result.riskLabel())
                .append("”。");
        if (latestScoreLine != null && positive(latestScoreLine.getTotalScore())) {
            builder.append(" 最新复试线总分为 ").append(format(latestScoreLine.getTotalScore())).append("。");
        }
        if (admissions.count() > 0) {
            builder.append(" 拟录取样本分数区间为 ")
                    .append(format(admissions.min()))
                    .append("-")
                    .append(format(admissions.max()))
                    .append("，平均分约 ")
                    .append(format(admissions.avg()))
                    .append("。");
        }
        EnrollmentPlan latestPlan = plans.isEmpty() ? null : plans.get(0);
        if (latestPlan != null) {
            builder.append(" 招生计划总数 ")
                    .append(value(latestPlan.getPlanTotal()))
                    .append("，统考名额 ")
                    .append(value(latestPlan.getUnifiedExamNum()))
                    .append("。");
        }
        if (firstChoice != null && firstChoice.getApplyCount() != null) {
            builder.append(" 一志愿统计报考人数 ").append(firstChoice.getApplyCount()).append("。");
        }
        if (!result.reasons().isEmpty()) {
            builder.append(" 主要依据：").append(String.join("、", result.reasons())).append("。");
        }
        return builder.toString();
    }

    private List<Map<String, Object>> buildSources(
            List<MajorScoreLine> scoreLines,
            ScoreSummary admissionSummary,
            ScoreSummary retestSummary,
            List<EnrollmentPlan> plans,
            FirstChoiceStats firstChoice,
            RetestScoreStats retestStats
    ) {
        List<Map<String, Object>> sources = new ArrayList<>();
        if (!scoreLines.isEmpty()) {
            sources.add(Maps.of("type", "major_score_line", "title", "复试线", "rows", scoreLines.stream().limit(5).map(this::scoreLineRow).toList()));
        }
        if (admissionSummary.count() > 0) {
            sources.add(Maps.of("type", "admission_list", "title", "拟录取名单", "summary", admissionSummary.toMap()));
        }
        if (retestSummary.count() > 0) {
            sources.add(Maps.of("type", "retest_list", "title", "复试名单", "summary", retestSummary.toMap()));
        }
        if (!plans.isEmpty()) {
            sources.add(Maps.of("type", "enrollment_plan", "title", "招生计划", "rows", plans.stream().limit(5).map(this::planRow).toList()));
        }
        if (firstChoice != null) {
            sources.add(Maps.of("type", "first_choice_stats", "title", "一志愿统计", "data", firstChoiceRow(firstChoice)));
        }
        if (retestStats != null) {
            sources.add(Maps.of("type", "retest_score_stats", "title", "复试统计", "data", retestStatsRow(retestStats)));
        }
        return sources;
    }

    private Map<String, Object> noPreciseEvaluation(int total, School school, MajorCatalog major, String reason) {
        return Maps.of(
                "totalScore", total,
                "chancePercent", null,
                "riskLabel", "数据不足",
                "summary", reason,
                "suggestions", List.of("建议先在后台补充该院校/专业的复试线、拟录取名单、招生计划等数据，再生成择校报告。"),
                "matchedSchool", schoolRow(school),
                "matchedMajor", majorRow(major),
                "sources", List.of(),
                "fallback", true,
                "fallbackReason", reason
        );
    }

    private boolean hasEvaluationData(ScoreSummary admissions, ScoreSummary retests, MajorScoreLine scoreLine, FirstChoiceStats firstChoice, RetestScoreStats retestStats) {
        return admissions.count() > 0
                || retests.count() > 0
                || (scoreLine != null && positive(scoreLine.getTotalScore()))
                || (firstChoice != null && (positive(firstChoice.getAvgScore()) || positive(firstChoice.getMinScore()) || positive(firstChoice.getMaxScore())))
                || (retestStats != null && (positive(retestStats.getMinScore()) || positive(retestStats.getMaxScore())));
    }

    private List<String> subjectLineFailures(ExamScores scores, MajorScoreLine line) {
        if (scores == null || line == null) {
            return List.of();
        }
        List<String> failures = new ArrayList<>();
        addSubjectFailure(failures, "政治/管综", scores.politics(), line.getPoliticsScore());
        addSubjectFailure(failures, "外语", scores.english(), line.getForeignLangScore());
        addSubjectFailure(failures, "业务课一", scores.math(), line.getMajorSubject1Score());
        addSubjectFailure(failures, "业务课二", scores.major(), line.getMajorSubject2Score());
        return failures;
    }

    private void addSubjectFailure(List<String> failures, String label, int actual, BigDecimal required) {
        if (!positive(required)) {
            return;
        }
        BigDecimal actualScore = BigDecimal.valueOf(actual);
        if (actualScore.compareTo(required) < 0) {
            failures.add(label + actual + " < " + format(required));
        }
    }

    private Optional<School> matchSchool(String target) {
        if (target.isBlank()) {
            return Optional.empty();
        }
        return schoolService.list(new LambdaQueryWrapper<School>().eq(School::getEnabled, 1))
                .stream()
                .filter(school -> contains(target, school.getSchoolName()) || contains(target, school.getSchoolCode()))
                .max(Comparator.comparingInt(school -> safeLength(school.getSchoolName())));
    }

    private Optional<MajorCatalog> matchMajor(String target, School school) {
        String majorCode = extractMajorCode(target);
        LambdaQueryWrapper<MajorCatalog> wrapper = new LambdaQueryWrapper<MajorCatalog>()
                .eq(MajorCatalog::getEnabled, 1)
                .eq(school != null, MajorCatalog::getSchoolId, school == null ? null : school.getId())
                .orderByDesc(MajorCatalog::getYear)
                .orderByDesc(MajorCatalog::getUpdateTime)
                .orderByDesc(MajorCatalog::getId);
        if (!majorCode.isBlank()) {
            wrapper.likeRight(MajorCatalog::getMajorCode, majorCode);
        }
        List<MajorCatalog> majors = majorService.list(wrapper);
        if (!majorCode.isBlank()) {
            return majors.stream().findFirst();
        }
        return majors.stream()
                .filter(major -> contains(target, major.getMajorName()) || contains(target, major.getMajorCode()))
                .max(Comparator
                        .comparingInt((MajorCatalog major) -> safeLength(major.getMajorName()))
                        .thenComparing(major -> Optional.ofNullable(major.getYear()).orElse(0)));
    }

    private String extractMajorCode(String target) {
        Matcher matcher = MAJOR_CODE_PATTERN.matcher(target);
        while (matcher.find()) {
            String value = matcher.group(1);
            if (!value.startsWith("20")) {
                return value;
            }
        }
        return "";
    }

    private ScoreSummary summarize(List<BigDecimal> scores) {
        if (scores.isEmpty()) {
            return new ScoreSummary(0, null, null, null);
        }
        BigDecimal min = scores.stream().min(BigDecimal::compareTo).orElse(null);
        BigDecimal max = scores.stream().max(BigDecimal::compareTo).orElse(null);
        BigDecimal total = scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avg = total.divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP);
        return new ScoreSummary(scores.size(), min, max, avg);
    }

    private Map<String, Object> schoolRow(School school) {
        if (school == null) {
            return Maps.of();
        }
        return Maps.of(
                "id", school.getId(),
                "schoolCode", school.getSchoolCode(),
                "schoolName", school.getSchoolName(),
                "region", school.getRegion(),
                "levelTags", school.getLevelTags(),
                "schoolTypeText", school.getSchoolTypeText()
        );
    }

    private Map<String, Object> majorRow(MajorCatalog major) {
        if (major == null) {
            return Maps.of();
        }
        return Maps.of(
                "id", major.getId(),
                "year", major.getYear(),
                "schoolId", major.getSchoolId(),
                "deptId", major.getDeptId(),
                "majorCode", major.getMajorCode(),
                "majorName", major.getMajorName(),
                "studyType", major.getStudyType()
        );
    }

    private Map<String, Object> scoreLineRow(MajorScoreLine line) {
        return Maps.of(
                "year", line.getYear(),
                "totalScore", line.getTotalScore(),
                "politicsScore", line.getPoliticsScore(),
                "foreignLangScore", line.getForeignLangScore(),
                "majorSubject1Score", line.getMajorSubject1Score(),
                "majorSubject2Score", line.getMajorSubject2Score(),
                "scoreType", line.getScoreType(),
                "remarks", line.getRemarks()
        );
    }

    private Map<String, Object> planRow(EnrollmentPlan plan) {
        return Maps.of(
                "year", plan.getYear(),
                "planTotal", plan.getPlanTotal(),
                "recommendExemptNum", plan.getRecommendExemptNum(),
                "unifiedExamNum", plan.getUnifiedExamNum(),
                "studyType", plan.getStudyType()
        );
    }

    private Map<String, Object> firstChoiceRow(FirstChoiceStats stats) {
        return Maps.of(
                "applyCount", stats.getApplyCount(),
                "firstChoiceNum", stats.getFirstChoiceNum(),
                "adjustmentNum", stats.getAdjustmentNum(),
                "maxScore", stats.getMaxScore(),
                "minScore", stats.getMinScore(),
                "avgScore", stats.getAvgScore()
        );
    }

    private Map<String, Object> retestStatsRow(RetestScoreStats stats) {
        return Maps.of(
                "retestPeopleCount", stats.getRetestPeopleCount(),
                "maxScore", stats.getMaxScore(),
                "minScore", stats.getMinScore()
        );
    }

    private boolean contains(String text, String keyword) {
        if (text == null || keyword == null || keyword.isBlank()) {
            return false;
        }
        if (text.contains(keyword)) {
            return true;
        }
        String normalizedText = normalizeMatchText(text);
        String normalizedKeyword = normalizeMatchText(keyword);
        return !normalizedKeyword.isBlank() && normalizedText.contains(normalizedKeyword);
    }

    private String normalizeMatchText(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("[\\s　·,，、/／()（）\\-]+", "");
    }

    private int compare(BigDecimal left, BigDecimal right) {
        if (left == null && right == null) return 0;
        if (left == null) return -1;
        if (right == null) return 1;
        return left.compareTo(right);
    }

    private boolean positive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    private int safeLength(String value) {
        return value == null ? 0 : value.length();
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private int number(Object value) {
        if (value == null) return 0;
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private String format(BigDecimal value) {
        if (value == null) {
            return "暂无";
        }
        return value.stripTrailingZeros().toPlainString();
    }

    private String value(Object value) {
        return value == null ? "暂无" : String.valueOf(value);
    }

    private record ScoreSummary(int count, BigDecimal min, BigDecimal max, BigDecimal avg) {
        Map<String, Object> toMap() {
            return Maps.of("count", count, "minScore", min, "maxScore", max, "avgScore", avg);
        }
    }

    private record ExamScores(int politics, int english, int math, int major) {}

    private record EvaluationResult(int chancePercent, String riskLabel, List<String> reasons) {}
}
