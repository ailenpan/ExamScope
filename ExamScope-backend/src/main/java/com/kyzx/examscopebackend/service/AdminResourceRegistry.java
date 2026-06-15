package com.kyzx.examscopebackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.kyzx.examscopebackend.entity.*;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class AdminResourceRegistry {
    private final Map<String, ResourceDefinition> resources = new LinkedHashMap<>();

    public AdminResourceRegistry(
            CrudServices.SchoolService schools,
            CrudServices.SchoolProfileService schoolProfiles,
            CrudServices.SchoolRankingService schoolRankings,
            CrudServices.SchoolMediaService schoolMedia,
            CrudServices.SchoolProfileFactService schoolFacts,
            CrudServices.SchoolCampusAddressService campusAddresses,
            CrudServices.SchoolSubjectService schoolSubjects,
            CrudServices.SchoolNoticeService schoolNotices,
            CrudServices.DepartmentService departments,
            CrudServices.MajorCategoryService majorCategories,
            CrudServices.MajorDictionaryService majorDictionaries,
            CrudServices.MajorCatalogService majorCatalogs,
            CrudServices.MajorResearchDirectionService majorDirections,
            CrudServices.EnrollmentPlanService enrollmentPlans,
            CrudServices.MajorScoreLineService scoreLines,
            CrudServices.FirstChoiceStatsService firstChoiceStats,
            CrudServices.AdjustmentStatsService adjustmentStats,
            CrudServices.RetestScoreStatsService retestStats,
            CrudServices.RetestListService retestList,
            CrudServices.AdmissionListService admissionList,
            CrudServices.AdjustmentNoticeService adjustmentNotices,
            CrudServices.HomeBannerService homeBanners,
            CrudServices.HomeActionCardService homeActionCards,
            CrudServices.HomeRankingItemService homeRankingItems,
            CrudServices.NoticeService notices,
            CrudServices.AdminUserService adminUsers,
            CrudServices.AppUserService appUsers
    ) {
        add("schools", School.class, schools, List.of("school_code", "school_name", "region", "school_type_text"));
        add("school-profiles", SchoolProfile.class, schoolProfiles, List.of("short_name", "english_name", "intro", "contact_phone"), schoolFilter());
        add("school-rankings", SchoolRanking.class, schoolRankings, List.of("ranking_name", "ranking_value"), schoolFilter());
        add("school-media", SchoolMedia.class, schoolMedia, List.of("title", "media_type", "media_url"), schoolFilter());
        add("school-facts", SchoolProfileFact.class, schoolFacts, List.of("fact_label", "fact_value"), schoolFilter());
        add("campus-addresses", SchoolCampusAddress.class, campusAddresses, List.of("campus_name", "address"), schoolFilter());
        add("school-subjects", SchoolSubject.class, schoolSubjects, List.of("subject_code", "subject_name", "evaluation"), schoolFilter());
        add("school-notices", SchoolNotice.class, schoolNotices, List.of("title", "summary", "content"), schoolFilter());
        add("departments", Department.class, departments, List.of("dept_name"), schoolFilter());
        add("major-categories", MajorCategory.class, majorCategories, List.of("code", "name", "degree_type"));
        add("major-dictionaries", MajorDictionary.class, majorDictionaries, List.of("major_code", "major_name", "degree_type", "category_code"), majorDictionaryFilter());
        add("major-catalogs", MajorCatalog.class, majorCatalogs, List.of("major_code", "major_name", "study_type"), schoolDeptYearFilter());
        add("major-directions", MajorResearchDirection.class, majorDirections, List.of("direction_code", "research_dir", "exam_type", "remarks"), schoolDeptMajorYearFilter());
        add("enrollment-plans", EnrollmentPlan.class, enrollmentPlans, List.of("study_type", "remarks"), schoolDeptMajorDirectionYearFilter());
        add("score-lines", MajorScoreLine.class, scoreLines, List.of("score_type", "remarks"), schoolDeptMajorDirectionYearFilter());
        add("first-choice-stats", FirstChoiceStats.class, firstChoiceStats, List.of("remarks"), majorDirectionFilter());
        add("adjustment-stats", AdjustmentStats.class, adjustmentStats, List.of("remarks"), majorDirectionFilter());
        add("retest-stats", RetestScoreStats.class, retestStats, List.of("remarks"), majorDirectionFilter());
        add("retest-list", RetestList.class, retestList, List.of("candidate_no", "candidate_name", "special_plan"), schoolMajorDirectionFilter());
        add("admission-list", AdmissionList.class, admissionList, List.of("candidate_no", "candidate_name", "candidate_type"), schoolMajorDirectionFilter());
        add("adjustment-notices", AdjustmentNotice.class, adjustmentNotices, List.of("title", "content", "study_type"), schoolMajorDirectionFilter());
        add("home-banners", HomeBanner.class, homeBanners, List.of("title", "subtitle"));
        add("home-action-cards", HomeActionCard.class, homeActionCards, List.of("title", "subtitle"));
        add("home-ranking-items", HomeRankingItem.class, homeRankingItems, List.of("ranking_type", "title", "subtitle"));
        add("notices", Notice.class, notices, List.of("title", "summary", "content"));
        add("admin-users", AdminUser.class, adminUsers, List.of("username", "real_name", "role", "status"));
        add("app-users", AppUser.class, appUsers, List.of("openid", "nickname", "status"));
    }

    private <T extends BaseEntity> void add(String name, Class<T> type, IService<T> service, List<String> searchableColumns) {
        add(name, type, service, searchableColumns, Map.of());
    }

    private <T extends BaseEntity> void add(String name, Class<T> type, IService<T> service, List<String> searchableColumns, Map<String, String> filterColumns) {
        resources.put(name, new ResourceDefinition(name, type, service, searchableColumns, filterColumns));
    }

    private Map<String, String> schoolFilter() {
        return Map.of("schoolId", "school_id");
    }

    private Map<String, String> majorFilter() {
        return Map.of("majorCatalogId", "major_catalog_id");
    }

    private Map<String, String> majorDirectionFilter() {
        return Map.of("majorCatalogId", "major_catalog_id", "researchDirectionId", "research_direction_id");
    }

    private Map<String, String> schoolDeptYearFilter() {
        return Map.of("schoolId", "school_id", "deptId", "dept_id", "year", "year");
    }

    private Map<String, String> majorDictionaryFilter() {
        return Map.of("majorCode", "major_code", "degreeType", "degree_type", "categoryCode", "category_code");
    }

    private Map<String, String> schoolMajorFilter() {
        return Map.of("schoolId", "school_id", "majorCatalogId", "major_catalog_id");
    }

    private Map<String, String> schoolMajorDirectionFilter() {
        return Map.of("schoolId", "school_id", "majorCatalogId", "major_catalog_id", "researchDirectionId", "research_direction_id");
    }

    private Map<String, String> schoolDeptMajorYearFilter() {
        return Map.of("schoolId", "school_id", "deptId", "dept_id", "majorCatalogId", "major_catalog_id", "year", "year");
    }

    private Map<String, String> schoolDeptMajorDirectionYearFilter() {
        return Map.of("schoolId", "school_id", "deptId", "dept_id", "majorCatalogId", "major_catalog_id", "researchDirectionId", "research_direction_id", "year", "year");
    }

    public ResourceDefinition get(String name) {
        ResourceDefinition definition = resources.get(name);
        if (definition == null) {
            throw new IllegalArgumentException("Unknown resource: " + name);
        }
        return definition;
    }

    public List<Map<String, Object>> metadata() {
        return resources.values().stream()
                .map(definition -> Map.<String, Object>of(
                        "name", definition.name(),
                        "type", definition.type().getSimpleName(),
                        "searchableColumns", definition.searchableColumns(),
                        "filterColumns", definition.filterColumns().keySet()
                ))
                .toList();
    }

    public record ResourceDefinition(String name, Class<? extends BaseEntity> type, IService service, List<String> searchableColumns, Map<String, String> filterColumns) {}
}
