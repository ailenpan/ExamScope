package com.kyzx.examscopebackend.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kyzx.examscopebackend.entity.*;
import com.kyzx.examscopebackend.mapper.*;
import org.springframework.stereotype.Service;

public class CrudServices {
    @Service
    public static class SchoolService extends ServiceImpl<SchoolMapper, School> {}
    @Service
    public static class SchoolProfileService extends ServiceImpl<SchoolProfileMapper, SchoolProfile> {}
    @Service
    public static class SchoolRankingService extends ServiceImpl<SchoolRankingMapper, SchoolRanking> {}
    @Service
    public static class SchoolMediaService extends ServiceImpl<SchoolMediaMapper, SchoolMedia> {}
    @Service
    public static class SchoolProfileFactService extends ServiceImpl<SchoolProfileFactMapper, SchoolProfileFact> {}
    @Service
    public static class SchoolCampusAddressService extends ServiceImpl<SchoolCampusAddressMapper, SchoolCampusAddress> {}
    @Service
    public static class SchoolSubjectService extends ServiceImpl<SchoolSubjectMapper, SchoolSubject> {}
    @Service
    public static class SchoolNoticeService extends ServiceImpl<SchoolNoticeMapper, SchoolNotice> {}
    @Service
    public static class DepartmentService extends ServiceImpl<DepartmentMapper, Department> {}
    @Service
    public static class MajorCategoryService extends ServiceImpl<MajorCategoryMapper, MajorCategory> {}
    @Service
    public static class MajorDictionaryService extends ServiceImpl<MajorDictionaryMapper, MajorDictionary> {}
    @Service
    public static class MajorCatalogService extends ServiceImpl<MajorCatalogMapper, MajorCatalog> {}
    @Service
    public static class MajorResearchDirectionService extends ServiceImpl<MajorResearchDirectionMapper, MajorResearchDirection> {}
    @Service
    public static class EnrollmentPlanService extends ServiceImpl<EnrollmentPlanMapper, EnrollmentPlan> {}
    @Service
    public static class MajorScoreLineService extends ServiceImpl<MajorScoreLineMapper, MajorScoreLine> {}
    @Service
    public static class FirstChoiceStatsService extends ServiceImpl<FirstChoiceStatsMapper, FirstChoiceStats> {}
    @Service
    public static class AdjustmentStatsService extends ServiceImpl<AdjustmentStatsMapper, AdjustmentStats> {}
    @Service
    public static class RetestScoreStatsService extends ServiceImpl<RetestScoreStatsMapper, RetestScoreStats> {}
    @Service
    public static class RetestListService extends ServiceImpl<RetestListMapper, RetestList> {}
    @Service
    public static class AdmissionListService extends ServiceImpl<AdmissionListMapper, AdmissionList> {}
    @Service
    public static class AdjustmentNoticeService extends ServiceImpl<AdjustmentNoticeMapper, AdjustmentNotice> {}
    @Service
    public static class HomeBannerService extends ServiceImpl<HomeBannerMapper, HomeBanner> {}
    @Service
    public static class HomeActionCardService extends ServiceImpl<HomeActionCardMapper, HomeActionCard> {}
    @Service
    public static class HomeRankingItemService extends ServiceImpl<HomeRankingItemMapper, HomeRankingItem> {}
    @Service
    public static class NoticeService extends ServiceImpl<NoticeMapper, Notice> {}
    @Service
    public static class AdminUserService extends ServiceImpl<AdminUserMapper, AdminUser> {}
    @Service
    public static class AppUserService extends ServiceImpl<AppUserMapper, AppUser> {}
}
