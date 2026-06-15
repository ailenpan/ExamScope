package com.kyzx.examscopebackend.controller.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.common.Maps;
import com.kyzx.examscopebackend.entity.MajorCatalog;
import com.kyzx.examscopebackend.entity.MajorScoreLine;
import com.kyzx.examscopebackend.entity.School;
import com.kyzx.examscopebackend.entity.SchoolProfile;
import com.kyzx.examscopebackend.service.CrudServices;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/home")
public class HomeApiController {
    private final CrudServices.HomeBannerService bannerService;
    private final CrudServices.HomeActionCardService actionCardService;
    private final CrudServices.SchoolService schoolService;
    private final CrudServices.SchoolProfileService profileService;
    private final CrudServices.MajorCatalogService majorService;
    private final CrudServices.MajorScoreLineService scoreLineService;
    private final CrudServices.NoticeService noticeService;
    private final CrudServices.AdjustmentNoticeService adjustmentNoticeService;

    public HomeApiController(
            CrudServices.HomeBannerService bannerService,
            CrudServices.HomeActionCardService actionCardService,
            CrudServices.SchoolService schoolService,
            CrudServices.SchoolProfileService profileService,
            CrudServices.MajorCatalogService majorService,
            CrudServices.MajorScoreLineService scoreLineService,
            CrudServices.NoticeService noticeService,
            CrudServices.AdjustmentNoticeService adjustmentNoticeService
    ) {
        this.bannerService = bannerService;
        this.actionCardService = actionCardService;
        this.schoolService = schoolService;
        this.profileService = profileService;
        this.majorService = majorService;
        this.scoreLineService = scoreLineService;
        this.noticeService = noticeService;
        this.adjustmentNoticeService = adjustmentNoticeService;
    }

    @GetMapping("/config")
    public ApiResponse<Map<String, Object>> config() {
        RankingData rankingData = rankingData();
        return ApiResponse.ok(Maps.of(
                "banners", bannerService.list(new LambdaQueryWrapper<com.kyzx.examscopebackend.entity.HomeBanner>().eq(com.kyzx.examscopebackend.entity.HomeBanner::getEnabled, 1).orderByAsc(com.kyzx.examscopebackend.entity.HomeBanner::getSortOrder)),
                "actionCards", actionCardService.list(new LambdaQueryWrapper<com.kyzx.examscopebackend.entity.HomeActionCard>().eq(com.kyzx.examscopebackend.entity.HomeActionCard::getEnabled, 1).orderByAsc(com.kyzx.examscopebackend.entity.HomeActionCard::getSortOrder)),
                "schoolRankings", schoolRankings(rankingData),
                "majorRankings", majorRankings(rankingData),
                "notices", noticeService.list(new LambdaQueryWrapper<com.kyzx.examscopebackend.entity.Notice>().eq(com.kyzx.examscopebackend.entity.Notice::getEnabled, 1).orderByAsc(com.kyzx.examscopebackend.entity.Notice::getSortOrder)),
                "adjustments", adjustmentNoticeService.list(new LambdaQueryWrapper<com.kyzx.examscopebackend.entity.AdjustmentNotice>().eq(com.kyzx.examscopebackend.entity.AdjustmentNotice::getEnabled, 1).orderByAsc(com.kyzx.examscopebackend.entity.AdjustmentNotice::getSortOrder))
        ));
    }

    private List<Map<String, Object>> schoolRankings(RankingData data) {
        Map<Long, List<MajorCatalog>> grouped = data.majors().stream()
                .collect(Collectors.groupingBy(MajorCatalog::getSchoolId));
        List<SchoolRankingScore> scores = new ArrayList<>();
        for (Map.Entry<Long, List<MajorCatalog>> entry : grouped.entrySet()) {
            School school = data.schools().get(entry.getKey());
            if (school == null) {
                continue;
            }
            int enrollCount = enrollmentTotal(entry.getValue());
            if (enrollCount > 0) {
                scores.add(new SchoolRankingScore(school, enrollCount));
            }
        }
        return scores.stream()
                .sorted(Comparator.comparingInt(SchoolRankingScore::enrollCount).reversed()
                        .thenComparing(item -> Objects.toString(item.school().getSchoolName(), "")))
                .limit(3)
                .map(item -> Maps.of(
                        "title", Objects.toString(item.school().getSchoolName(), ""),
                        "subtitle", schoolSubtitle(item.school()),
                        "metricLabel", "招生人数",
                        "metricValue", String.valueOf(item.enrollCount()),
                        "logoUrl", data.logos().getOrDefault(item.school().getId(), ""),
                        "targetId", item.school().getId()
                ))
                .toList();
    }

    private List<Map<String, Object>> majorRankings(RankingData data) {
        Map<String, List<ScoreLineItem>> grouped = data.items().stream()
                .filter(item -> item.major().getMajorCode() != null && !item.major().getMajorCode().isBlank())
                .collect(Collectors.groupingBy(item -> item.major().getMajorCode()));
        List<MajorRankingScore> scores = new ArrayList<>();
        for (Map.Entry<String, List<ScoreLineItem>> entry : grouped.entrySet()) {
            List<ScoreLineItem> items = entry.getValue();
            if (items.isEmpty()) {
                continue;
            }
            BigDecimal average = averageScore(items.stream().map(item -> item.line().getTotalScore()).toList());
            ScoreLineItem representative = items.stream()
                    .max(Comparator.comparing(item -> item.line().getTotalScore()))
                    .orElse(items.get(0));
            Set<Long> schoolIds = new HashSet<>();
            for (ScoreLineItem item : items) {
                schoolIds.add(item.school().getId());
            }
            scores.add(new MajorRankingScore(entry.getKey(), majorName(representative.major()), average, representative.major().getId(), schoolIds.size()));
        }
        return scores.stream()
                .sorted(Comparator.comparing(MajorRankingScore::average).reversed()
                        .thenComparing(MajorRankingScore::majorCode))
                .limit(3)
                .map(item -> Maps.of(
                        "title", item.majorName(),
                        "subtitle", item.majorCode() + " · 覆盖 " + item.schoolCount() + " 所院校",
                        "metricLabel", "平均复试线",
                        "metricValue", scoreText(item.average()),
                        "targetId", item.targetId()
                ))
                .toList();
    }

    private RankingData rankingData() {
        List<School> schools = schoolService.list(new LambdaQueryWrapper<School>().eq(School::getEnabled, 1));
        if (schools.isEmpty()) {
            return new RankingData(Map.of(), Map.of(), List.of(), List.of());
        }
        Map<Long, School> schoolMap = schools.stream().collect(Collectors.toMap(School::getId, school -> school, (a, b) -> a));
        List<SchoolProfile> profiles = profileService.list(new LambdaQueryWrapper<SchoolProfile>()
                        .eq(SchoolProfile::getEnabled, 1)
                        .in(SchoolProfile::getSchoolId, schoolMap.keySet())
                        .orderByDesc(SchoolProfile::getUpdateTime)
                        .orderByDesc(SchoolProfile::getId));
        Map<Long, String> logoMap = schoolLogos(profiles);
        List<MajorCatalog> majors = majorService.list(new LambdaQueryWrapper<MajorCatalog>()
                .eq(MajorCatalog::getEnabled, 1)
                .in(MajorCatalog::getSchoolId, schoolMap.keySet()));
        if (majors.isEmpty()) {
            return new RankingData(schoolMap, logoMap, List.of(), List.of());
        }
        Map<Long, MajorCatalog> majorMap = majors.stream().collect(Collectors.toMap(MajorCatalog::getId, major -> major, (a, b) -> a));
        List<MajorScoreLine> lines = scoreLineService.list(new LambdaQueryWrapper<MajorScoreLine>()
                .eq(MajorScoreLine::getEnabled, 1)
                .in(MajorScoreLine::getMajorCatalogId, majorMap.keySet())
                .gt(MajorScoreLine::getTotalScore, BigDecimal.ZERO));
        if (lines.isEmpty()) {
            return new RankingData(schoolMap, logoMap, majors, List.of());
        }
        lines.sort(latestScoreLineComparator());
        Map<Long, MajorScoreLine> latestByMajor = new HashMap<>();
        for (MajorScoreLine line : lines) {
            if (line.getMajorCatalogId() != null && !latestByMajor.containsKey(line.getMajorCatalogId())) {
                latestByMajor.put(line.getMajorCatalogId(), line);
            }
        }
        List<ScoreLineItem> items = new ArrayList<>();
        for (Map.Entry<Long, MajorScoreLine> entry : latestByMajor.entrySet()) {
            MajorCatalog major = majorMap.get(entry.getKey());
            School school = major == null ? null : schoolMap.get(major.getSchoolId());
            if (major != null && school != null) {
                items.add(new ScoreLineItem(school, major, entry.getValue()));
            }
        }
        return new RankingData(schoolMap, logoMap, majors, items);
    }

    private int enrollmentTotal(List<MajorCatalog> majors) {
        int total = 0;
        for (MajorCatalog major : majors) {
            if (major.getEnrollmentNum() != null && major.getEnrollmentNum() > 0) {
                total += major.getEnrollmentNum();
            }
        }
        return total;
    }

    private Map<Long, String> schoolLogos(List<SchoolProfile> profiles) {
        Map<Long, String> logos = new HashMap<>();
        for (SchoolProfile profile : profiles) {
            if (profile.getSchoolId() == null) {
                continue;
            }
            String logo = Objects.toString(profile.getLogoUrl(), "").trim();
            if (logo.isBlank()) {
                continue;
            }
            String current = logos.get(profile.getSchoolId());
            if (current == null || (isDefaultLogo(current) && !isDefaultLogo(logo))) {
                logos.put(profile.getSchoolId(), logo);
            }
        }
        return logos;
    }

    private boolean isDefaultLogo(String logo) {
        return "/static/logo.png".equals(logo) || "static/logo.png".equals(logo);
    }

    private Comparator<MajorScoreLine> latestScoreLineComparator() {
        return Comparator
                .comparing(MajorScoreLine::getYear, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(MajorScoreLine::getUpdateTime, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(MajorScoreLine::getId, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private BigDecimal averageScore(List<BigDecimal> scores) {
        BigDecimal total = BigDecimal.ZERO;
        int count = 0;
        for (BigDecimal score : scores) {
            if (score != null && score.compareTo(BigDecimal.ZERO) > 0) {
                total = total.add(score);
                count++;
            }
        }
        if (count == 0) {
            return BigDecimal.ZERO;
        }
        return total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }

    private String scoreText(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            return "";
        }
        return value.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private String schoolSubtitle(School school) {
        String region = Objects.toString(school.getRegion(), "").trim();
        String type = schoolTypeText(school);
        if (region.isBlank()) {
            return type;
        }
        if (type.isBlank()) {
            return region;
        }
        return region + " · " + type;
    }

    private String schoolTypeText(School school) {
        if (school.getSchoolTypeText() != null && !school.getSchoolTypeText().isBlank()) {
            return school.getSchoolTypeText();
        }
        return String.join(" ", Objects.toString(school.getLevelTags(), ""), Objects.toString(school.getSchoolCategory(), "")).trim();
    }

    private String majorName(MajorCatalog major) {
        if (major.getMajorName() != null && !major.getMajorName().isBlank()) {
            return major.getMajorName();
        }
        return Objects.toString(major.getMajorCode(), "");
    }

    private record RankingData(Map<Long, School> schools, Map<Long, String> logos, List<MajorCatalog> majors, List<ScoreLineItem> items) {}
    private record ScoreLineItem(School school, MajorCatalog major, MajorScoreLine line) {}
    private record SchoolRankingScore(School school, int enrollCount) {}
    private record MajorRankingScore(String majorCode, String majorName, BigDecimal average, Long targetId, int schoolCount) {}
}
