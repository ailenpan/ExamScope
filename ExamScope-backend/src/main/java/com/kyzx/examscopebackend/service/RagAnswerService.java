package com.kyzx.examscopebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyzx.examscopebackend.common.Maps;
import com.kyzx.examscopebackend.entity.AdjustmentStats;
import com.kyzx.examscopebackend.entity.AdmissionList;
import com.kyzx.examscopebackend.entity.EnrollmentPlan;
import com.kyzx.examscopebackend.entity.FirstChoiceStats;
import com.kyzx.examscopebackend.entity.MajorCatalog;
import com.kyzx.examscopebackend.entity.MajorResearchDirection;
import com.kyzx.examscopebackend.entity.MajorScoreLine;
import com.kyzx.examscopebackend.entity.RetestList;
import com.kyzx.examscopebackend.entity.RetestScoreStats;
import com.kyzx.examscopebackend.entity.School;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class RagAnswerService {
    private static final Pattern YEAR_PATTERN = Pattern.compile("(20\\d{2})");
    private static final Pattern MAJOR_CODE_PATTERN = Pattern.compile("(?<!\\d)(0\\d{3,5}|1\\d{3,5})(?!\\d)");
    private static final Pattern SUBJECT_NUMBER_PATTERN = Pattern.compile("(?<!\\d)(\\d{3,5})(?!\\d)");
    private static final int SAMPLE_LIMIT = 80;

    private final CrudServices.SchoolService schoolService;
    private final CrudServices.MajorCatalogService majorService;
    private final CrudServices.MajorResearchDirectionService majorDirectionService;
    private final CrudServices.MajorScoreLineService scoreLineService;
    private final CrudServices.AdmissionListService admissionListService;
    private final CrudServices.RetestListService retestListService;
    private final CrudServices.FirstChoiceStatsService firstChoiceStatsService;
    private final CrudServices.AdjustmentStatsService adjustmentStatsService;
    private final CrudServices.RetestScoreStatsService retestScoreStatsService;
    private final CrudServices.EnrollmentPlanService enrollmentPlanService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${examscope.ai.enabled:true}")
    private boolean aiEnabled;

    @Value("${examscope.ai.api-key:}")
    private String apiKey;

    @Value("${examscope.ai.base-url:https://api.deepseek.com/v1}")
    private String baseUrl;

    @Value("${examscope.ai.model:deepseek-chat}")
    private String model;

    @Value("${examscope.ai.timeout-seconds:30}")
    private int timeoutSeconds;

    public RagAnswerService(
            CrudServices.SchoolService schoolService,
            CrudServices.MajorCatalogService majorService,
            CrudServices.MajorResearchDirectionService majorDirectionService,
            CrudServices.MajorScoreLineService scoreLineService,
            CrudServices.AdmissionListService admissionListService,
            CrudServices.RetestListService retestListService,
            CrudServices.FirstChoiceStatsService firstChoiceStatsService,
            CrudServices.AdjustmentStatsService adjustmentStatsService,
            CrudServices.RetestScoreStatsService retestScoreStatsService,
            CrudServices.EnrollmentPlanService enrollmentPlanService,
            ObjectMapper objectMapper
    ) {
        this.schoolService = schoolService;
        this.majorService = majorService;
        this.majorDirectionService = majorDirectionService;
        this.scoreLineService = scoreLineService;
        this.admissionListService = admissionListService;
        this.retestListService = retestListService;
        this.firstChoiceStatsService = firstChoiceStatsService;
        this.adjustmentStatsService = adjustmentStatsService;
        this.retestScoreStatsService = retestScoreStatsService;
        this.enrollmentPlanService = enrollmentPlanService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    public Map<String, Object> answer(String question) {
        String cleanQuestion = question == null ? "" : question.trim();
        if (cleanQuestion.isBlank()) {
            return noDataResponse(cleanQuestion, "请输入具体的院校、专业或考情问题。");
        }

        String subjectCode = extractSubjectCode(cleanQuestion);
        if (isSubjectSchoolQuery(cleanQuestion, subjectCode)) {
            return answerSubjectQuery(cleanQuestion, subjectCode);
        }

        School school = matchSchool(cleanQuestion).orElse(null);
        MajorCatalog major = matchMajor(cleanQuestion, school).orElse(null);
        RagContext context = loadContext(cleanQuestion, school, major);
        if (!context.hasUsefulData()) {
            return noDataResponse(cleanQuestion, "系统暂未收录该院校/专业精确数据，建议参考研招网或学校研究生院官网。");
        }

        String promptContext = buildPromptContext(context);
        String answer = null;
        boolean fallback = true;
        String fallbackReason = "";
        if (aiEnabled && apiKey != null && !apiKey.isBlank()) {
            try {
                answer = callOpenAiCompatible(cleanQuestion, promptContext);
                fallback = false;
            } catch (Exception ex) {
                fallbackReason = "大模型接口调用失败，已返回本地数据库规则回答。";
            }
        } else {
            fallbackReason = "未配置大模型 API Key，已返回本地数据库规则回答。";
        }
        if (answer == null || answer.isBlank()) {
            answer = buildLocalAnswer(cleanQuestion, context);
        }

        return Maps.of(
                "answer", answer,
                "sources", context.sources(),
                "matchedSchool", schoolRow(context.school()),
                "matchedMajor", majorRow(context.major()),
                "fallback", fallback,
                "fallbackReason", fallbackReason
        );
    }

    private Optional<School> matchSchool(String question) {
        return schoolService.list(new LambdaQueryWrapper<School>().eq(School::getEnabled, 1))
                .stream()
                .filter(school -> contains(question, school.getSchoolName()) || contains(question, school.getSchoolCode()))
                .max(Comparator.comparingInt(school -> safeLength(school.getSchoolName())));
    }

    private Optional<MajorCatalog> matchMajor(String question, School school) {
        String majorCode = extractMajorCode(question);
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
                .filter(major -> contains(question, major.getMajorName()) || contains(question, major.getMajorCode()))
                .max(Comparator
                        .comparingInt((MajorCatalog major) -> safeLength(major.getMajorName()))
                        .thenComparing(major -> Optional.ofNullable(major.getYear()).orElse(0)));
    }

    private Map<String, Object> answerSubjectQuery(String question, String subjectCode) {
        School school = matchSchool(question).orElse(null);
        LambdaQueryWrapper<MajorCatalog> wrapper = new LambdaQueryWrapper<MajorCatalog>()
                .eq(MajorCatalog::getEnabled, 1)
                .eq(school != null, MajorCatalog::getSchoolId, school == null ? null : school.getId())
                .and(q -> q.like(MajorCatalog::getMajorSubject1, subjectCode).or().like(MajorCatalog::getMajorSubject2, subjectCode))
                .orderByAsc(MajorCatalog::getSchoolId)
                .orderByDesc(MajorCatalog::getYear)
                .orderByAsc(MajorCatalog::getMajorCode)
                .last("limit 100");
        List<MajorCatalog> matchedMajors = majorService.list(wrapper);
        List<MajorResearchDirection> matchedDirections = majorDirectionService.list(new LambdaQueryWrapper<MajorResearchDirection>()
                .eq(MajorResearchDirection::getEnabled, 1)
                .eq(school != null, MajorResearchDirection::getSchoolId, school == null ? null : school.getId())
                .and(q -> q.like(MajorResearchDirection::getMajorSubject1, subjectCode).or().like(MajorResearchDirection::getMajorSubject2, subjectCode))
                .orderByAsc(MajorResearchDirection::getSchoolId)
                .orderByDesc(MajorResearchDirection::getYear)
                .orderByAsc(MajorResearchDirection::getMajorCatalogId)
                .orderByAsc(MajorResearchDirection::getSortOrder)
                .orderByAsc(MajorResearchDirection::getId)
                .last("limit 200"));
        Map<Long, MajorCatalog> directionMajors = loadMajorsByDirectionRows(matchedDirections);
        List<MajorCatalog> narrowedMajors = matchedMajors.stream()
                .filter(major -> contains(question, major.getMajorName()) || contains(question, major.getMajorCode()))
                .toList();
        List<MajorResearchDirection> narrowedDirections = matchedDirections.stream()
                .filter(direction -> mentionsMajor(question, directionMajors.get(direction.getMajorCatalogId())))
                .toList();
        if (!narrowedMajors.isEmpty() || !narrowedDirections.isEmpty()) {
            matchedMajors = narrowedMajors;
            matchedDirections = narrowedDirections;
        }
        if (matchedMajors.isEmpty() && matchedDirections.isEmpty()) {
            return Maps.of(
                    "answer", "系统暂未收录专业课包含 " + subjectCode + " 的院校数据，建议以研招网或学校研究生院官网为准。",
                    "sources", List.of(),
                    "matchedSchool", schoolRow(school),
                    "matchedMajor", Maps.of(),
                    "fallback", true,
                    "fallbackReason", "考试科目反查未命中数据"
            );
        }

        List<MajorCatalog> allMatchedMajors = mergeMajors(matchedMajors, matchedDirections.stream()
                .map(direction -> directionMajors.get(direction.getMajorCatalogId()))
                .filter(Objects::nonNull)
                .toList());
        Map<Long, School> schools = loadSchoolsByMajorRows(allMatchedMajors);
        List<Map<String, Object>> resolvedRows = new ArrayList<>();
        List<Map<String, Object>> unresolvedRows = new ArrayList<>();
        for (MajorCatalog major : matchedMajors) {
            School matchedSchool = schools.get(major.getSchoolId());
            if (matchedSchool == null) {
                unresolvedRows.add(unresolvedSubjectMajorRow(major));
            } else if (hasCatalogSubject(major)) {
                resolvedRows.add(subjectMajorRow(major, matchedSchool));
            }
        }
        for (MajorResearchDirection direction : matchedDirections) {
            MajorCatalog major = directionMajors.get(direction.getMajorCatalogId());
            if (major == null) {
                unresolvedRows.add(unresolvedSubjectDirectionRow(direction));
                continue;
            }
            School matchedSchool = schools.get(major.getSchoolId());
            if (matchedSchool == null) {
                unresolvedRows.add(unresolvedSubjectMajorRow(major));
            } else if (hasDirectionSubject(direction)) {
                resolvedRows.add(subjectDirectionRow(major, direction, matchedSchool));
            }
        }
        List<Map<String, Object>> displayRows = mergeSubjectRows(resolvedRows);
        long schoolCount = displayRows.stream()
                .map(row -> row.get("schoolId"))
                .filter(Objects::nonNull)
                .distinct()
                .count();
        List<Map<String, Object>> sources = List.of(Maps.of(
                "type", "subject_major_catalog",
                "title", "考试科目反查专业目录",
                "subjectCode", subjectCode,
                "schoolCount", schoolCount,
                "majorCount", displayRows.size(),
                "items", displayRows,
                "unresolvedCount", unresolvedRows.size(),
                "unresolvedItems", unresolvedRows
        ));

        String answer = null;
        boolean fallback = true;
        String fallbackReason = "";
        if (aiEnabled && apiKey != null && !apiKey.isBlank()) {
            try {
                answer = callOpenAiCompatible(question, buildSubjectPromptContext(subjectCode, sources));
                fallback = false;
            } catch (Exception ex) {
                fallbackReason = "大模型接口调用失败，已返回本地数据库规则回答。";
            }
        } else {
            fallbackReason = "未配置大模型 API Key，已返回本地数据库规则回答。";
        }
        if (answer == null || answer.isBlank()) {
            answer = buildSubjectLocalAnswer(subjectCode, displayRows, unresolvedRows.size());
        }

        return Maps.of(
                "answer", answer,
                "sources", sources,
                "matchedSchool", schoolRow(school),
                "matchedMajor", Maps.of(),
                "fallback", fallback,
                "fallbackReason", fallbackReason
        );
    }

    private RagContext loadContext(String question, School matchedSchool, MajorCatalog matchedMajor) {
        School school = matchedSchool;
        MajorCatalog major = matchedMajor;
        if (school == null && major != null) {
            school = schoolService.getById(major.getSchoolId());
        }

        List<Integer> years = extractYears(question);
        List<Map<String, Object>> sources = new ArrayList<>();
        if (school != null) {
            sources.add(Maps.of("type", "school", "title", "院校基础信息", "schoolName", school.getSchoolName(), "schoolCode", school.getSchoolCode()));
        }

        List<MajorCatalog> relatedMajors = List.of();
        if (school != null && major == null) {
            relatedMajors = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                    .eq(MajorCatalog::getEnabled, 1)
                    .eq(MajorCatalog::getSchoolId, school.getId())
                    .orderByDesc(MajorCatalog::getYear)
                    .orderByAsc(MajorCatalog::getMajorCode)
                    .last("limit 8"));
            if (!relatedMajors.isEmpty()) {
                sources.add(Maps.of(
                        "type", "major_catalog",
                        "title", "院校开设专业",
                        "count", relatedMajors.size(),
                        "items", relatedMajors.stream().map(this::majorRow).toList()
                ));
            }
        }

        List<MajorScoreLine> scoreLines = List.of();
        List<AdmissionList> admissions = List.of();
        List<RetestList> retests = List.of();
        List<EnrollmentPlan> plans = List.of();
        List<MajorResearchDirection> majorDirections = List.of();
        FirstChoiceStats firstChoice = null;
        AdjustmentStats adjustment = null;
        RetestScoreStats retestStats = null;
        if (major != null) {
            sources.add(Maps.of("type", "major_catalog", "title", "专业目录", "data", majorRow(major)));

            majorDirections = loadMajorDirections(major.getId());
            List<Map<String, Object>> subjectGroups = buildMajorSubjectGroups(major, majorDirections);
            if (!subjectGroups.isEmpty()) {
                sources.add(Maps.of(
                        "type", "major_subject_groups",
                        "title", "专业研究方向考试科目",
                        "count", subjectGroups.size(),
                        "items", subjectGroups
                ));
            }

            LambdaQueryWrapper<MajorScoreLine> scoreLineWrapper = new LambdaQueryWrapper<MajorScoreLine>()
                    .eq(MajorScoreLine::getEnabled, 1)
                    .eq(MajorScoreLine::getMajorCatalogId, major.getId())
                    .orderByDesc(MajorScoreLine::getYear)
                    .orderByDesc(MajorScoreLine::getUpdateTime)
                    .orderByDesc(MajorScoreLine::getId);
            if (!years.isEmpty()) {
                scoreLineWrapper.in(MajorScoreLine::getYear, years);
            }
            scoreLines = scoreLineService.list(scoreLineWrapper);
            if (!scoreLines.isEmpty()) {
                sources.add(Maps.of("type", "major_score_line", "title", "复试线", "rows", scoreLines.stream().map(this::scoreLineRow).toList()));
            }

            admissions = admissionListService.list(new LambdaQueryWrapper<AdmissionList>()
                    .eq(AdmissionList::getEnabled, 1)
                    .eq(AdmissionList::getMajorCatalogId, major.getId())
                    .orderByDesc(AdmissionList::getPreliminaryScore)
                    .last("limit " + SAMPLE_LIMIT));
            ScoreSummary admissionSummary = summarizeAdmissions(admissions);
            if (admissionSummary.count() > 0) {
                sources.add(Maps.of("type", "admission_list", "title", "拟录取名单", "summary", admissionSummary.toMap()));
            }

            retests = retestListService.list(new LambdaQueryWrapper<RetestList>()
                    .eq(RetestList::getEnabled, 1)
                    .eq(RetestList::getMajorCatalogId, major.getId())
                    .orderByDesc(RetestList::getPreliminaryScore)
                    .last("limit " + SAMPLE_LIMIT));
            ScoreSummary retestSummary = summarizeRetests(retests);
            if (retestSummary.count() > 0) {
                sources.add(Maps.of("type", "retest_list", "title", "复试名单", "summary", retestSummary.toMap()));
            }

            LambdaQueryWrapper<EnrollmentPlan> planWrapper = new LambdaQueryWrapper<EnrollmentPlan>()
                    .eq(EnrollmentPlan::getEnabled, 1)
                    .eq(EnrollmentPlan::getMajorCatalogId, major.getId())
                    .orderByDesc(EnrollmentPlan::getYear);
            if (!years.isEmpty()) {
                planWrapper.in(EnrollmentPlan::getYear, years);
            }
            plans = enrollmentPlanService.list(planWrapper);
            if (!plans.isEmpty()) {
                sources.add(Maps.of("type", "enrollment_plan", "title", "招生计划", "rows", plans.stream().map(this::planRow).toList()));
            }

            firstChoice = firstChoiceStatsService.getOne(new LambdaQueryWrapper<FirstChoiceStats>()
                    .eq(FirstChoiceStats::getEnabled, 1)
                    .eq(FirstChoiceStats::getMajorCatalogId, major.getId())
                    .last("limit 1"));
            if (firstChoice != null) {
                sources.add(Maps.of("type", "first_choice_stats", "title", "一志愿统计", "data", firstChoiceRow(firstChoice)));
            }

            adjustment = adjustmentStatsService.getOne(new LambdaQueryWrapper<AdjustmentStats>()
                    .eq(AdjustmentStats::getEnabled, 1)
                    .eq(AdjustmentStats::getMajorCatalogId, major.getId())
                    .last("limit 1"));
            if (adjustment != null) {
                sources.add(Maps.of("type", "adjustment_stats", "title", "调剂统计", "data", adjustmentRow(adjustment)));
            }

            retestStats = retestScoreStatsService.getOne(new LambdaQueryWrapper<RetestScoreStats>()
                    .eq(RetestScoreStats::getEnabled, 1)
                    .eq(RetestScoreStats::getMajorCatalogId, major.getId())
                    .last("limit 1"));
            if (retestStats != null) {
                sources.add(Maps.of("type", "retest_score_stats", "title", "复试成绩统计", "data", retestStatsRow(retestStats)));
            }
        }

        return new RagContext(school, major, relatedMajors, majorDirections, scoreLines, admissions, retests, plans, firstChoice, adjustment, retestStats, sources);
    }

    private String buildPromptContext(RagContext context) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(Maps.of(
                    "matchedSchool", schoolRow(context.school()),
                    "matchedMajor", majorRow(context.major()),
                    "sources", context.sources()
            ));
        } catch (JsonProcessingException ex) {
            return String.valueOf(context.sources());
        }
    }

    private String callOpenAiCompatible(String question, String promptContext) throws IOException, InterruptedException {
        String systemPrompt = """
                你是考研择校评估与考情查询助手。你必须只依据用户问题和系统提供的数据库资料回答。
                禁止编造未提供的分数线、招生人数、复试比例、政策或年份。
                如果资料不足，请明确说明“系统暂未收录精确数据”，并建议用户以学校研究生院官网或研招网为准。
                回答要中文、简洁、适合考研择校场景，并尽量引用数据来源类型。
                """;
        Map<String, Object> payload = Maps.of(
                "model", model,
                "temperature", 0.2,
                "messages", List.of(
                        Maps.of("role", "system", "content", systemPrompt),
                        Maps.of("role", "user", "content", "用户问题：\n" + question + "\n\n数据库资料：\n" + promptContext)
                )
        );
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(chatCompletionsUrl()))
                .timeout(Duration.ofSeconds(Math.max(5, timeoutSeconds)))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey.trim())
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("AI API returned HTTP " + response.statusCode());
        }
        JsonNode root = objectMapper.readTree(response.body());
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        return content.isMissingNode() ? "" : content.asText();
    }

    private String chatCompletionsUrl() {
        String normalized = baseUrl == null || baseUrl.isBlank() ? "https://api.deepseek.com/v1" : baseUrl.trim();
        if (normalized.endsWith("/chat/completions")) {
            return normalized;
        }
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized + "/chat/completions";
    }

    private String buildLocalAnswer(String question, RagContext context) {
        StringBuilder builder = new StringBuilder();
        builder.append("根据系统本地数据库检索结果，");
        if (context.school() != null) {
            builder.append("已匹配到院校：").append(context.school().getSchoolName()).append("。");
        }
        if (context.major() != null) {
            builder.append("已匹配到专业：").append(context.major().getMajorCode()).append(" ").append(context.major().getMajorName()).append("。");
        }
        List<Map<String, Object>> subjectGroups = context.major() == null
                ? List.of()
                : buildMajorSubjectGroups(context.major(), context.majorDirections());
        if (!subjectGroups.isEmpty()) {
            builder.append("考试科目按研究方向汇总如下：");
            subjectGroups.stream().limit(6).forEach(group -> builder
                    .append(formatSubjectGroup(group))
                    .append("；"));
        }
        ScoreSummary admissions = summarizeAdmissions(context.admissions());
        ScoreSummary retests = summarizeRetests(context.retests());
        if (!context.scoreLines().isEmpty()) {
            builder.append("复试线数据：");
            context.scoreLines().stream().limit(3).forEach(line -> builder
                    .append(line.getYear()).append("年总分线").append(format(line.getTotalScore())).append("；"));
        }
        if (admissions.count() > 0) {
            builder.append("拟录取名单样本共").append(admissions.count()).append("条，初试分数区间")
                    .append(format(admissions.min())).append("-").append(format(admissions.max()))
                    .append("，平均分约").append(format(admissions.avg())).append("。");
        }
        if (retests.count() > 0) {
            builder.append("复试名单样本共").append(retests.count()).append("条，初试分数区间")
                    .append(format(retests.min())).append("-").append(format(retests.max())).append("。");
        }
        if (context.firstChoice() != null) {
            builder.append("一志愿统计显示报考人数")
                    .append(value(context.firstChoice().getApplyCount()))
                    .append("，一志愿录取/进入样本人数")
                    .append(value(context.firstChoice().getFirstChoiceNum()))
                    .append("。");
        }
        if (context.adjustment() != null) {
            builder.append("调剂统计显示调剂录取人数")
                    .append(value(context.adjustment().getAdjAdmissionNum()))
                    .append("，调剂分数区间")
                    .append(format(context.adjustment().getAdjMinScore()))
                    .append("-")
                    .append(format(context.adjustment().getAdjMaxScore()))
                    .append("。");
        }
        if (context.major() == null && !context.relatedMajors().isEmpty()) {
            builder.append("该院校已收录部分专业：");
            context.relatedMajors().stream().limit(5).forEach(major -> builder
                    .append(major.getMajorCode()).append(" ").append(major.getMajorName()).append("；"));
        }
        builder.append("以上结论仅基于系统已收录数据，具体招生政策请以学校研究生院官网和研招网为准。");
        return builder.toString();
    }

    private Map<String, Object> noDataResponse(String question, String message) {
        return Maps.of(
                "answer", message,
                "sources", List.of(),
                "matchedSchool", Maps.of(),
                "matchedMajor", Maps.of(),
                "fallback", true,
                "fallbackReason", "数据库未命中足够资料"
        );
    }

    private String extractSubjectCode(String question) {
        Matcher matcher = SUBJECT_NUMBER_PATTERN.matcher(question);
        while (matcher.find()) {
            String value = matcher.group(1);
            if (value.length() == 4 && value.startsWith("20")) {
                continue;
            }
            if (value.length() == 3) {
                return value;
            }
            if (value.endsWith("408")) {
                return "408";
            }
        }
        return "";
    }

    private boolean isSubjectSchoolQuery(String question, String subjectCode) {
        if (subjectCode == null || subjectCode.isBlank()) {
            return false;
        }
        return contains(question, "考")
                || contains(question, "考试")
                || contains(question, "科目")
                || contains(question, "专业课")
                || contains(question, "院校")
                || contains(question, "学校")
                || contains(question, "哪些")
                || contains(question, "有哪些");
    }

    private Map<Long, School> loadSchoolsByMajorRows(List<MajorCatalog> majors) {
        Set<Long> schoolIds = new LinkedHashSet<>();
        for (MajorCatalog major : majors) {
            if (major.getSchoolId() != null) {
                schoolIds.add(major.getSchoolId());
            }
        }
        if (schoolIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, School> result = new LinkedHashMap<>();
        schoolService.list(new LambdaQueryWrapper<School>().in(School::getId, schoolIds))
                .forEach(school -> result.put(school.getId(), school));
        return result;
    }

    private Map<Long, MajorCatalog> loadMajorsByDirectionRows(List<MajorResearchDirection> directions) {
        Set<Long> majorIds = new LinkedHashSet<>();
        for (MajorResearchDirection direction : directions) {
            if (direction.getMajorCatalogId() != null) {
                majorIds.add(direction.getMajorCatalogId());
            }
        }
        if (majorIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, MajorCatalog> result = new LinkedHashMap<>();
        majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                        .eq(MajorCatalog::getEnabled, 1)
                        .in(MajorCatalog::getId, majorIds))
                .forEach(major -> result.put(major.getId(), major));
        return result;
    }

    private List<MajorCatalog> mergeMajors(List<MajorCatalog> first, List<MajorCatalog> second) {
        Map<Long, MajorCatalog> result = new LinkedHashMap<>();
        for (MajorCatalog major : first) {
            if (major != null && major.getId() != null) {
                result.put(major.getId(), major);
            }
        }
        for (MajorCatalog major : second) {
            if (major != null && major.getId() != null) {
                result.putIfAbsent(major.getId(), major);
            }
        }
        return new ArrayList<>(result.values());
    }

    private List<MajorResearchDirection> loadMajorDirections(Long majorCatalogId) {
        if (majorCatalogId == null) {
            return List.of();
        }
        return majorDirectionService.list(new LambdaQueryWrapper<MajorResearchDirection>()
                .eq(MajorResearchDirection::getEnabled, 1)
                .eq(MajorResearchDirection::getMajorCatalogId, majorCatalogId)
                .orderByAsc(MajorResearchDirection::getSortOrder)
                .orderByAsc(MajorResearchDirection::getId));
    }

    private List<Map<String, Object>> buildMajorSubjectGroups(MajorCatalog major, List<MajorResearchDirection> directions) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (MajorResearchDirection direction : directions) {
            if (hasDirectionSubject(direction)) {
                rows.add(directionSubjectGroupRow(major, direction));
            }
        }
        if (rows.isEmpty() && hasCatalogSubject(major)) {
            rows.add(catalogSubjectGroupRow(major));
        }
        return mergeSubjectRows(rows);
    }

    private Map<String, Object> catalogSubjectGroupRow(MajorCatalog major) {
        return Maps.of(
                "sourceType", "major_catalog",
                "majorCatalogId", major.getId(),
                "year", major.getYear(),
                "majorCode", major.getMajorCode(),
                "majorName", major.getMajorName(),
                "studyType", major.getStudyType(),
                "politics", major.getPolitics(),
                "foreignLang", major.getForeignLang(),
                "majorSubject1", major.getMajorSubject1(),
                "majorSubject2", major.getMajorSubject2(),
                "directions", List.of("专业目录")
        );
    }

    private Map<String, Object> directionSubjectGroupRow(MajorCatalog major, MajorResearchDirection direction) {
        return Maps.of(
                "sourceType", "major_research_direction",
                "majorCatalogId", major == null ? direction.getMajorCatalogId() : major.getId(),
                "year", direction.getYear(),
                "majorCode", major == null ? "" : major.getMajorCode(),
                "majorName", major == null ? "" : major.getMajorName(),
                "studyType", major == null ? "" : major.getStudyType(),
                "directionId", direction.getId(),
                "directionCode", direction.getDirectionCode(),
                "researchDir", direction.getResearchDir(),
                "examType", direction.getExamType(),
                "politics", coalesceText(direction.getPolitics(), major == null ? null : major.getPolitics()),
                "foreignLang", coalesceText(direction.getForeignLang(), major == null ? null : major.getForeignLang()),
                "majorSubject1", coalesceText(direction.getMajorSubject1(), major == null ? null : major.getMajorSubject1()),
                "majorSubject2", coalesceText(direction.getMajorSubject2(), major == null ? null : major.getMajorSubject2()),
                "directions", List.of(directionLabel(direction))
        );
    }

    private List<Map<String, Object>> mergeSubjectRows(List<Map<String, Object>> rows) {
        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String key = subjectCombinationKey(row);
            Map<String, Object> existing = grouped.get(key);
            if (existing == null) {
                Map<String, Object> copy = new LinkedHashMap<>(row);
                copy.put("directions", new ArrayList<>(asStringList(row.get("directions"))));
                grouped.put(key, copy);
                continue;
            }
            List<String> directions = asStringList(existing.get("directions"));
            for (String direction : asStringList(row.get("directions"))) {
                if (!directions.contains(direction)) {
                    directions.add(direction);
                }
            }
            existing.put("directions", directions);
        }
        return new ArrayList<>(grouped.values());
    }

    private String subjectCombinationKey(Map<String, Object> row) {
        return safeText(row.get("schoolId")) + "|"
                + safeText(row.get("majorCatalogId")) + "|"
                + safeText(row.get("politics")) + "|"
                + safeText(row.get("foreignLang")) + "|"
                + safeText(row.get("majorSubject1")) + "|"
                + safeText(row.get("majorSubject2"));
    }

    private List<String> asStringList(Object value) {
        if (value instanceof List<?> list) {
            return new ArrayList<>(list.stream().map(String::valueOf).toList());
        }
        if (value == null || String.valueOf(value).isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(List.of(String.valueOf(value)));
    }

    private boolean mentionsMajor(String question, MajorCatalog major) {
        return major != null && (contains(question, major.getMajorName()) || contains(question, major.getMajorCode()));
    }

    private boolean hasCatalogSubject(MajorCatalog major) {
        return major != null && (!isBlank(major.getPolitics())
                || !isBlank(major.getForeignLang())
                || !isBlank(major.getMajorSubject1())
                || !isBlank(major.getMajorSubject2()));
    }

    private boolean hasDirectionSubject(MajorResearchDirection direction) {
        return direction != null && (!isBlank(direction.getPolitics())
                || !isBlank(direction.getForeignLang())
                || !isBlank(direction.getMajorSubject1())
                || !isBlank(direction.getMajorSubject2()));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String coalesceText(String first, String second) {
        return isBlank(first) ? second : first;
    }

    private String safeText(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String directionLabel(MajorResearchDirection direction) {
        String code = direction.getDirectionCode();
        String name = direction.getResearchDir();
        if (isBlank(code) && isBlank(name)) {
            return "方向" + direction.getId();
        }
        if (isBlank(code)) {
            return name;
        }
        if (isBlank(name)) {
            return code;
        }
        return code + " " + name;
    }

    private Map<String, Object> subjectMajorRow(MajorCatalog major, School school) {
        return Maps.of(
                "sourceType", "major_catalog",
                "schoolId", major.getSchoolId(),
                "schoolName", school == null ? "未知院校" : school.getSchoolName(),
                "schoolCode", school == null ? "" : school.getSchoolCode(),
                "majorCatalogId", major.getId(),
                "year", major.getYear(),
                "majorCode", major.getMajorCode(),
                "majorName", major.getMajorName(),
                "studyType", major.getStudyType(),
                "politics", major.getPolitics(),
                "foreignLang", major.getForeignLang(),
                "majorSubject1", major.getMajorSubject1(),
                "majorSubject2", major.getMajorSubject2(),
                "directions", List.of("专业目录")
        );
    }

    private Map<String, Object> subjectDirectionRow(MajorCatalog major, MajorResearchDirection direction, School school) {
        Map<String, Object> row = directionSubjectGroupRow(major, direction);
        row.put("schoolId", major.getSchoolId());
        row.put("schoolName", school == null ? "" : school.getSchoolName());
        row.put("schoolCode", school == null ? "" : school.getSchoolCode());
        return row;
    }

    private Map<String, Object> unresolvedSubjectMajorRow(MajorCatalog major) {
        return Maps.of(
                "schoolId", major.getSchoolId(),
                "majorCatalogId", major.getId(),
                "year", major.getYear(),
                "majorCode", major.getMajorCode(),
                "majorName", major.getMajorName(),
                "majorSubject1", major.getMajorSubject1(),
                "majorSubject2", major.getMajorSubject2(),
                "reason", "school row not found"
        );
    }

    private Map<String, Object> unresolvedSubjectDirectionRow(MajorResearchDirection direction) {
        return Maps.of(
                "schoolId", direction.getSchoolId(),
                "majorCatalogId", direction.getMajorCatalogId(),
                "researchDirectionId", direction.getId(),
                "year", direction.getYear(),
                "directionCode", direction.getDirectionCode(),
                "researchDir", direction.getResearchDir(),
                "politics", direction.getPolitics(),
                "foreignLang", direction.getForeignLang(),
                "majorSubject1", direction.getMajorSubject1(),
                "majorSubject2", direction.getMajorSubject2(),
                "reason", "major catalog row not found"
        );
    }

    private String buildSubjectPromptContext(String subjectCode, List<Map<String, Object>> sources) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(Maps.of(
                    "queryType", "subject_to_school",
                    "subjectCode", subjectCode,
                    "instruction", "Only items are resolved schools that can be shown to users. Do not recommend unresolvedItems as schools; mention them only as data-maintenance issues if needed.",
                    "sources", sources
            ));
        } catch (JsonProcessingException ex) {
            return String.valueOf(sources);
        }
    }

    private String buildSubjectLocalAnswer(String subjectCode, List<Map<String, Object>> rows, int unresolvedCount) {
        if (rows.isEmpty()) {
            return "系统命中了专业课包含 " + subjectCode + " 的专业目录记录，但这些记录没有关联到院校字典。请先维护 school 表或重新导入院校基础数据，再进行院校列表查询。";
        }

        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String schoolName = String.valueOf(row.get("schoolName"));
            grouped.computeIfAbsent(schoolName, key -> new ArrayList<>()).add(row);
        }

        StringBuilder builder = new StringBuilder();
        builder.append("根据系统已收录的专业目录，专业课包含 ")
                .append(subjectCode)
                .append(" 的院校共有 ")
                .append(grouped.size())
                .append(" 所，命中专业 ")
                .append(rows.size())
                .append(" 条。");
        int count = 0;
        for (Map.Entry<String, List<Map<String, Object>>> entry : grouped.entrySet()) {
            if (count >= 10) {
                builder.append("其余院校可在专业目录中继续筛选查看。");
                break;
            }
            builder.append(entry.getKey()).append("：");
            entry.getValue().stream().limit(3).forEach(row -> builder
                    .append(row.getOrDefault("majorCode", ""))
                    .append(" ")
                    .append(row.getOrDefault("majorName", ""))
                    .append("（")
                    .append(row.getOrDefault("majorSubject1", ""))
                    .append(" / ")
                    .append(row.getOrDefault("majorSubject2", ""))
                    .append("）；"));
            count++;
        }
        if (unresolvedCount > 0) {
            builder.append("另有 ")
                    .append(unresolvedCount)
                    .append(" 条专业目录记录因院校字典缺失未展示，建议在后台补齐院校基础数据。");
        }
        builder.append("以上结果仅基于系统当前收录的专业目录数据，最终考试科目请以学校研究生院官网和研招网为准。");
        return builder.toString();
    }

    private String buildSubjectLocalAnswer(String subjectCode, List<Map<String, Object>> rows) {
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String schoolName = String.valueOf(row.getOrDefault("schoolName", "未知院校"));
            grouped.computeIfAbsent(schoolName, key -> new ArrayList<>()).add(row);
        }

        StringBuilder builder = new StringBuilder();
        builder.append("根据系统已收录的专业目录，专业课包含 ")
                .append(subjectCode)
                .append(" 的院校共有 ")
                .append(grouped.size())
                .append(" 所，命中专业 ")
                .append(rows.size())
                .append(" 条。");
        int count = 0;
        for (Map.Entry<String, List<Map<String, Object>>> entry : grouped.entrySet()) {
            if (count >= 10) {
                builder.append("其余院校可在专业目录中继续筛选查看。");
                break;
            }
            builder.append(entry.getKey()).append("：");
            entry.getValue().stream().limit(3).forEach(row -> builder
                    .append(row.getOrDefault("majorCode", ""))
                    .append(" ")
                    .append(row.getOrDefault("majorName", ""))
                    .append("（")
                    .append(row.getOrDefault("majorSubject1", ""))
                    .append(" / ")
                    .append(row.getOrDefault("majorSubject2", ""))
                    .append("）；"));
            count++;
        }
        builder.append("以上结果仅基于系统当前收录的专业目录数据，最终考试科目请以学校研究生院官网和研招网为准。");
        return builder.toString();
    }

    private String extractMajorCode(String question) {
        Matcher matcher = MAJOR_CODE_PATTERN.matcher(question);
        while (matcher.find()) {
            String value = matcher.group(1);
            if (!value.startsWith("20")) {
                return value;
            }
        }
        return "";
    }

    private List<Integer> extractYears(String question) {
        Set<Integer> years = new LinkedHashSet<>();
        Matcher matcher = YEAR_PATTERN.matcher(question);
        while (matcher.find()) {
            years.add(Integer.parseInt(matcher.group(1)));
        }
        return List.copyOf(years);
    }

    private boolean contains(String text, String keyword) {
        return text != null && keyword != null && !keyword.isBlank() && text.contains(keyword);
    }

    private int safeLength(String value) {
        return value == null ? 0 : value.length();
    }

    private ScoreSummary summarizeAdmissions(List<AdmissionList> rows) {
        List<BigDecimal> scores = rows.stream().map(AdmissionList::getPreliminaryScore).filter(this::positive).toList();
        return summarize(scores);
    }

    private ScoreSummary summarizeRetests(List<RetestList> rows) {
        List<BigDecimal> scores = rows.stream().map(RetestList::getPreliminaryScore).filter(this::positive).toList();
        return summarize(scores);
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

    private boolean positive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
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
                "studyType", major.getStudyType(),
                "researchDir", major.getResearchDir(),
                "enrollmentNum", major.getEnrollmentNum(),
                "politics", major.getPolitics(),
                "foreignLang", major.getForeignLang(),
                "majorSubject1", major.getMajorSubject1(),
                "majorSubject2", major.getMajorSubject2()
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
                "studyType", plan.getStudyType(),
                "remarks", plan.getRemarks()
        );
    }

    private Map<String, Object> firstChoiceRow(FirstChoiceStats stats) {
        return Maps.of(
                "applyCount", stats.getApplyCount(),
                "firstChoiceNum", stats.getFirstChoiceNum(),
                "adjustmentNum", stats.getAdjustmentNum(),
                "maxScore", stats.getMaxScore(),
                "minScore", stats.getMinScore(),
                "avgScore", stats.getAvgScore(),
                "remarks", stats.getRemarks()
        );
    }

    private Map<String, Object> adjustmentRow(AdjustmentStats stats) {
        return Maps.of(
                "adjAdmissionNum", stats.getAdjAdmissionNum(),
                "adjMaxScore", stats.getAdjMaxScore(),
                "adjMinScore", stats.getAdjMinScore(),
                "adjAvgScore", stats.getAdjAvgScore(),
                "remarks", stats.getRemarks()
        );
    }

    private Map<String, Object> retestStatsRow(RetestScoreStats stats) {
        return Maps.of(
                "retestPeopleCount", stats.getRetestPeopleCount(),
                "maxScore", stats.getMaxScore(),
                "minScore", stats.getMinScore(),
                "avgPoliticsMgt", stats.getAvgPoliticsMgt(),
                "avgForeignLang", stats.getAvgForeignLang(),
                "avgMajorSubject1", stats.getAvgMajorSubject1(),
                "avgMajorSubject2", stats.getAvgMajorSubject2(),
                "remarks", stats.getRemarks()
        );
    }

    private String formatSubjectGroup(Map<String, Object> group) {
        List<String> directions = asStringList(group.get("directions"));
        String directionText = directions.isEmpty() ? "专业目录" : String.join("、", directions);
        return safeText(group.get("majorCode")) + " "
                + safeText(group.get("majorName"))
                + "（适用方向：" + directionText
                + "，科目：" + safeText(group.get("politics"))
                + " / " + safeText(group.get("foreignLang"))
                + " / " + safeText(group.get("majorSubject1"))
                + " / " + safeText(group.get("majorSubject2"))
                + "）";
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

    private record RagContext(
            School school,
            MajorCatalog major,
            List<MajorCatalog> relatedMajors,
            List<MajorResearchDirection> majorDirections,
            List<MajorScoreLine> scoreLines,
            List<AdmissionList> admissions,
            List<RetestList> retests,
            List<EnrollmentPlan> plans,
            FirstChoiceStats firstChoice,
            AdjustmentStats adjustment,
            RetestScoreStats retestStats,
            List<Map<String, Object>> sources
    ) {
        boolean hasUsefulData() {
            return school != null
                    || major != null
                    || !relatedMajors.isEmpty()
                    || !scoreLines.isEmpty()
                    || !admissions.isEmpty()
                    || !retests.isEmpty()
                    || !plans.isEmpty()
                    || firstChoice != null
                    || adjustment != null
                    || retestStats != null;
        }
    }
}
