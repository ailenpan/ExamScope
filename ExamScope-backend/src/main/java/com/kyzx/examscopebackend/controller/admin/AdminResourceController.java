package com.kyzx.examscopebackend.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.common.PageResult;
import com.kyzx.examscopebackend.entity.*;
import com.kyzx.examscopebackend.security.PasswordHasher;
import com.kyzx.examscopebackend.service.AdminResourceRegistry;
import com.kyzx.examscopebackend.service.CrudServices;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
public class AdminResourceController {
    private final AdminResourceRegistry registry;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final PasswordHasher passwordHasher;
    private final CrudServices.DepartmentService departmentService;
    private final CrudServices.MajorDictionaryService majorDictionaryService;
    private final CrudServices.MajorCatalogService majorService;
    private final CrudServices.MajorResearchDirectionService majorDirectionService;
    private final CrudServices.EnrollmentPlanService enrollmentPlanService;
    private final CrudServices.MajorScoreLineService scoreLineService;
    private final CrudServices.FirstChoiceStatsService firstChoiceService;
    private final CrudServices.AdjustmentStatsService adjustmentService;
    private final CrudServices.RetestScoreStatsService retestStatsService;
    private final CrudServices.AdmissionListService admissionListService;
    private final CrudServices.RetestListService retestListService;
    private final CrudServices.AdjustmentNoticeService adjustmentNoticeService;

    public AdminResourceController(
            AdminResourceRegistry registry,
            PasswordHasher passwordHasher,
            CrudServices.DepartmentService departmentService,
            CrudServices.MajorDictionaryService majorDictionaryService,
            CrudServices.MajorCatalogService majorService,
            CrudServices.MajorResearchDirectionService majorDirectionService,
            CrudServices.EnrollmentPlanService enrollmentPlanService,
            CrudServices.MajorScoreLineService scoreLineService,
            CrudServices.FirstChoiceStatsService firstChoiceService,
            CrudServices.AdjustmentStatsService adjustmentService,
            CrudServices.RetestScoreStatsService retestStatsService,
            CrudServices.AdmissionListService admissionListService,
            CrudServices.RetestListService retestListService,
            CrudServices.AdjustmentNoticeService adjustmentNoticeService
    ) {
        this.registry = registry;
        this.passwordHasher = passwordHasher;
        this.departmentService = departmentService;
        this.majorDictionaryService = majorDictionaryService;
        this.majorService = majorService;
        this.majorDirectionService = majorDirectionService;
        this.enrollmentPlanService = enrollmentPlanService;
        this.scoreLineService = scoreLineService;
        this.firstChoiceService = firstChoiceService;
        this.adjustmentService = adjustmentService;
        this.retestStatsService = retestStatsService;
        this.admissionListService = admissionListService;
        this.retestListService = retestListService;
        this.adjustmentNoticeService = adjustmentNoticeService;
    }

    @GetMapping("/resources")
    public ApiResponse<List<Map<String, Object>>> resources() {
        return ApiResponse.ok(registry.metadata());
    }

    @GetMapping("/resources/{resource}")
    public ApiResponse<PageResult<Object>> page(
            @PathVariable String resource,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) Integer enabled,
            @RequestParam Map<String, String> params
    ) {
        AdminResourceRegistry.ResourceDefinition definition = registry.get(resource);
        QueryWrapper<BaseEntity> wrapper = new QueryWrapper<>();
        if (enabled != null) {
            wrapper.eq("enabled", enabled);
        }
        definition.filterColumns().forEach((param, column) -> {
            String value = params.get(param);
            if (value != null && !value.isBlank()) {
                wrapper.eq(column, value);
            }
        });
        if (keyword != null && !keyword.isBlank() && !definition.searchableColumns().isEmpty()) {
            wrapper.and(group -> {
                for (String column : definition.searchableColumns()) {
                    group.or().like(column, keyword);
                }
            });
        }
        if ("schools".equals(resource)) {
            wrapper.orderByAsc("school_code");
        } else if ("school-rankings".equals(resource) || "home-banners".equals(resource)) {
            wrapper.orderByAsc("sort_order", "id");
        } else if ("major-dictionaries".equals(resource)) {
            wrapper.orderByAsc("major_code");
        } else if ("major-directions".equals(resource)) {
            wrapper.orderByAsc("sort_order", "id");
        } else {
            wrapper.orderByDesc("update_time");
        }
        IPage<Object> result = definition.service().page(new Page<>(page, size), wrapper);
        List<Object> records = result.getRecords().stream().map(record -> sanitize(resource, record)).toList();
        return ApiResponse.ok(new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @GetMapping("/resources/{resource}/{id}")
    public ApiResponse<Object> detail(@PathVariable String resource, @PathVariable Long id) {
        return ApiResponse.ok(sanitize(resource, registry.get(resource).service().getById(id)));
    }

    @PostMapping("/resources/{resource}")
    public ApiResponse<Object> create(@PathVariable String resource, @RequestBody Map<String, Object> body) {
        AdminResourceRegistry.ResourceDefinition definition = registry.get(resource);
        BaseEntity entity = toEntity(resource, definition, body);
        if (entity.getEnabled() == null) {
            entity.setEnabled(1);
        }
        definition.service().save(entity);
        return ApiResponse.ok(sanitize(resource, entity));
    }

    @PutMapping("/resources/{resource}/{id}")
    public ApiResponse<Object> update(@PathVariable String resource, @PathVariable Long id, @RequestBody Map<String, Object> body) {
        AdminResourceRegistry.ResourceDefinition definition = registry.get(resource);
        BaseEntity entity = toEntity(resource, definition, body);
        entity.setId(id);
        definition.service().updateById(entity);
        return ApiResponse.ok(sanitize(resource, definition.service().getById(id)));
    }

    @PutMapping("/resources/{resource}/{id}/enabled")
    public ApiResponse<Boolean> enabled(@PathVariable String resource, @PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer enabled = Number.class.isInstance(body.get("enabled"))
                ? ((Number) body.get("enabled")).intValue()
                : Integer.valueOf(String.valueOf(body.getOrDefault("enabled", "1")));
        boolean ok = registry.get(resource).service().update(new UpdateWrapper<BaseEntity>()
                .eq("id", id)
                .set("enabled", enabled));
        return ApiResponse.ok(ok);
    }

    @DeleteMapping("/resources/{resource}/{id}")
    public ApiResponse<Boolean> delete(@PathVariable String resource, @PathVariable Long id) {
        List<Long> majorIds = "schools".equals(resource) ? schoolMajorIds(id) : List.of();
        List<Long> directionIds = "major-catalogs".equals(resource) ? majorDirectionIds(id) : List.of();
        boolean ok = registry.get(resource).service().removeById(id);
        if (ok && "schools".equals(resource)) {
            cascadeDeleteSchool(id, majorIds);
        } else if (ok && "major-catalogs".equals(resource)) {
            cascadeDeleteMajors(List.of(id), directionIds);
        } else if (ok && "major-directions".equals(resource)) {
            cascadeDeleteDirections(List.of(id));
        }
        return ApiResponse.ok(ok);
    }

    @PostMapping("/resources/{resource}/batch")
    public ApiResponse<Integer> batch(@PathVariable String resource, @RequestBody List<Map<String, Object>> rows) {
        AdminResourceRegistry.ResourceDefinition definition = registry.get(resource);
        List<BaseEntity> entities = rows.stream().map(row -> toEntity(resource, definition, row)).toList();
        definition.service().saveOrUpdateBatch(entities);
        return ApiResponse.ok(entities.size());
    }

    private BaseEntity toEntity(String resource, AdminResourceRegistry.ResourceDefinition definition, Map<String, Object> body) {
        Map<String, Object> copy = new java.util.LinkedHashMap<>(body);
        if ("admin-users".equals(resource) && copy.containsKey("password")) {
            Object raw = copy.remove("password");
            if (raw != null && !String.valueOf(raw).isBlank()) {
                copy.put("passwordHash", passwordHasher.hash(String.valueOf(raw)));
            }
        }
        if ("schools".equals(resource)) {
            copy.remove("majorCount");
            copy.remove("enrollCount");
        }
        BaseEntity entity = (BaseEntity) objectMapper.convertValue(copy, definition.type());
        if ("major-catalogs".equals(resource) && entity instanceof MajorCatalog major) {
            normalizeMajorCatalog(major);
        }
        if ("major-directions".equals(resource) && entity instanceof MajorResearchDirection direction) {
            normalizeMajorDirection(direction);
        }
        if ("score-lines".equals(resource) && entity instanceof MajorScoreLine scoreLine) {
            normalizeScoreLine(scoreLine);
        }
        return entity;
    }

    private void normalizeScoreLine(MajorScoreLine scoreLine) {
        if (scoreLine.getMajorCatalogId() == null) {
            return;
        }
        MajorCatalog major = majorService.getById(scoreLine.getMajorCatalogId());
        if (major == null) {
            return;
        }
        if (scoreLine.getSchoolId() == null) {
            scoreLine.setSchoolId(major.getSchoolId());
        }
        if (scoreLine.getDeptId() == null) {
            scoreLine.setDeptId(major.getDeptId());
        }
        if (scoreLine.getYear() == null) {
            scoreLine.setYear(major.getYear());
        }
        if (scoreLine.getScoreType() == null || scoreLine.getScoreType().isBlank()) {
            scoreLine.setScoreType("复试线");
        }
    }

    private void normalizeMajorDirection(MajorResearchDirection direction) {
        if (direction.getMajorCatalogId() == null) {
            return;
        }
        MajorCatalog major = majorService.getById(direction.getMajorCatalogId());
        if (major == null) {
            return;
        }
        if (direction.getSchoolId() == null) {
            direction.setSchoolId(major.getSchoolId());
        }
        if (direction.getDeptId() == null) {
            direction.setDeptId(major.getDeptId());
        }
        if (direction.getYear() == null) {
            direction.setYear(major.getYear());
        }
        if (direction.getDirectionCode() == null || direction.getDirectionCode().isBlank()) {
            direction.setDirectionCode("00");
        }
        if (direction.getSortOrder() == null) {
            direction.setSortOrder(0);
        }
    }

    private void normalizeMajorCatalog(MajorCatalog major) {
        MajorDictionary dictionary = resolveDictionary(major);
        if (dictionary == null) {
            return;
        }
        major.setMajorDictionaryId(dictionary.getId());
        major.setMajorCode(dictionary.getMajorCode());
        major.setMajorName(dictionary.getMajorName());
    }

    private MajorDictionary resolveDictionary(MajorCatalog major) {
        if (major.getMajorDictionaryId() != null) {
            MajorDictionary dictionary = majorDictionaryService.getById(major.getMajorDictionaryId());
            if (dictionary != null) {
                return dictionary;
            }
        }
        String code = clean(major.getMajorCode());
        if (code.isBlank()) {
            return null;
        }
        MajorDictionary dictionary = majorDictionaryService.getOne(new LambdaQueryWrapper<MajorDictionary>()
                .eq(MajorDictionary::getMajorCode, code)
                .last("limit 1"));
        if (dictionary != null) {
            return dictionary;
        }
        dictionary = new MajorDictionary();
        dictionary.setMajorCode(code);
        dictionary.setMajorName(clean(major.getMajorName()).isBlank() ? code : clean(major.getMajorName()));
        dictionary.setDegreeType(inferDegreeType(code));
        dictionary.setCategoryCode(inferCategoryCode(code));
        dictionary.setSortOrder(0);
        dictionary.setEnabled(1);
        majorDictionaryService.save(dictionary);
        return dictionary;
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String inferCategoryCode(String code) {
        if (code.length() >= 4) {
            return code.substring(0, 4);
        }
        if (code.length() >= 2) {
            return code.substring(0, 2);
        }
        return code;
    }

    private String inferDegreeType(String code) {
        List<String> professionalPrefixes = List.of(
                "0151", "0251", "0252", "0253", "0254", "0255", "0256",
                "0351", "0352", "0353", "0354", "0451", "0452", "0453", "0454",
                "0551", "0552", "0553", "0651", "0851", "0853", "0854", "0855",
                "0856", "0857", "0858", "0859", "0860", "0861", "0951", "0952",
                "0953", "0954", "1051", "1052", "1053", "1054", "1055", "1056",
                "1057", "1151", "1251", "1252", "1253", "1254", "1255", "1256",
                "1352", "1353", "1354", "1355", "1356", "1357", "1451", "1452"
        );
        for (String prefix : professionalPrefixes) {
            if (code.startsWith(prefix)) {
                return "专业型硕士";
            }
        }
        return "学术型硕士";
    }

    private Object sanitize(String resource, Object value) {
        if ("schools".equals(resource) && value instanceof School school) {
            Map<String, Object> map = objectMapper.convertValue(school, Map.class);
            SchoolSummary summary = schoolSummary(school.getId());
            map.put("majorCount", summary.majorCount());
            map.put("enrollCount", summary.enrollCount());
            return map;
        }
        if ("major-dictionaries".equals(resource) && value instanceof MajorDictionary dictionary) {
            Map<String, Object> map = objectMapper.convertValue(dictionary, Map.class);
            map.put("schoolCount", dictionarySchoolCount(dictionary.getId()));
            return map;
        }
        return sanitize(value);
    }

    private Object sanitize(Object value) {
        if (value instanceof AdminUser user) {
            Map<String, Object> map = objectMapper.convertValue(user, Map.class);
            map.remove("passwordHash");
            return map;
        }
        return value;
    }

    private List<Long> schoolMajorIds(Long schoolId) {
        return majorService.list(new QueryWrapper<MajorCatalog>().eq("school_id", schoolId))
                .stream().map(MajorCatalog::getId).toList();
    }

    private List<Long> schoolDirectionIds(Long schoolId) {
        return majorDirectionService.list(new QueryWrapper<MajorResearchDirection>().eq("school_id", schoolId))
                .stream().map(MajorResearchDirection::getId).toList();
    }

    private List<Long> majorDirectionIds(Long majorCatalogId) {
        return majorDirectionService.list(new QueryWrapper<MajorResearchDirection>().eq("major_catalog_id", majorCatalogId))
                .stream().map(MajorResearchDirection::getId).toList();
    }

    private long dictionarySchoolCount(Long dictionaryId) {
        if (dictionaryId == null) {
            return 0L;
        }
        return majorService.list(new QueryWrapper<MajorCatalog>()
                        .eq("major_dictionary_id", dictionaryId)
                        .eq("enabled", 1))
                .stream()
                .map(MajorCatalog::getSchoolId)
                .filter(Objects::nonNull)
                .distinct()
                .count();
    }

    private void cascadeDeleteSchool(Long schoolId, List<Long> majorIds) {
        List<Long> directionIds = schoolDirectionIds(schoolId);
        departmentService.remove(new QueryWrapper<Department>().eq("school_id", schoolId));
        majorService.remove(new QueryWrapper<MajorCatalog>().eq("school_id", schoolId));
        majorDirectionService.remove(new QueryWrapper<MajorResearchDirection>().eq("school_id", schoolId));
        enrollmentPlanService.remove(new QueryWrapper<EnrollmentPlan>().eq("school_id", schoolId));
        admissionListService.remove(new QueryWrapper<AdmissionList>().eq("school_id", schoolId));
        retestListService.remove(new QueryWrapper<RetestList>().eq("school_id", schoolId));
        adjustmentNoticeService.remove(new QueryWrapper<AdjustmentNotice>().eq("school_id", schoolId));

        if (majorIds.isEmpty()) {
            return;
        }
        cascadeDeleteMajors(majorIds, directionIds);
    }

    private void cascadeDeleteMajors(List<Long> majorIds, List<Long> directionIds) {
        if (majorIds.isEmpty()) {
            return;
        }
        majorDirectionService.remove(new QueryWrapper<MajorResearchDirection>().in("major_catalog_id", majorIds));
        enrollmentPlanService.remove(new QueryWrapper<EnrollmentPlan>().in("major_catalog_id", majorIds));
        scoreLineService.remove(new QueryWrapper<MajorScoreLine>().in("major_catalog_id", majorIds));
        firstChoiceService.remove(new QueryWrapper<FirstChoiceStats>().in("major_catalog_id", majorIds));
        adjustmentService.remove(new QueryWrapper<AdjustmentStats>().in("major_catalog_id", majorIds));
        retestStatsService.remove(new QueryWrapper<RetestScoreStats>().in("major_catalog_id", majorIds));
        admissionListService.remove(new QueryWrapper<AdmissionList>().in("major_catalog_id", majorIds));
        retestListService.remove(new QueryWrapper<RetestList>().in("major_catalog_id", majorIds));
        adjustmentNoticeService.remove(new QueryWrapper<AdjustmentNotice>().in("major_catalog_id", majorIds));
        cascadeDeleteDirections(directionIds);
    }

    private void cascadeDeleteDirections(List<Long> directionIds) {
        if (directionIds.isEmpty()) {
            return;
        }
        enrollmentPlanService.remove(new QueryWrapper<EnrollmentPlan>().in("research_direction_id", directionIds));
        scoreLineService.remove(new QueryWrapper<MajorScoreLine>().in("research_direction_id", directionIds));
        firstChoiceService.remove(new QueryWrapper<FirstChoiceStats>().in("research_direction_id", directionIds));
        adjustmentService.remove(new QueryWrapper<AdjustmentStats>().in("research_direction_id", directionIds));
        retestStatsService.remove(new QueryWrapper<RetestScoreStats>().in("research_direction_id", directionIds));
        admissionListService.remove(new QueryWrapper<AdmissionList>().in("research_direction_id", directionIds));
        retestListService.remove(new QueryWrapper<RetestList>().in("research_direction_id", directionIds));
        adjustmentNoticeService.remove(new QueryWrapper<AdjustmentNotice>().in("research_direction_id", directionIds));
    }

    private SchoolSummary schoolSummary(Long schoolId) {
        List<MajorCatalog> allMajors = majorService.list(new QueryWrapper<MajorCatalog>()
                .eq("school_id", schoolId)
                .eq("enabled", 1));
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

    private QueryWrapper<EnrollmentPlan> planWrapper(Long schoolId, Integer latestYear, List<Long> majorIds) {
        QueryWrapper<EnrollmentPlan> wrapper = new QueryWrapper<EnrollmentPlan>()
                .eq("school_id", schoolId)
                .eq("enabled", 1)
                .in("major_catalog_id", majorIds);
        if (latestYear != null) {
            wrapper.eq("year", latestYear);
        }
        return wrapper;
    }

    private record SchoolSummary(int majorCount, int enrollCount) {}
}
