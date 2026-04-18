package com.sms.school.service;

import com.sms.common.exception.BusinessException;
import com.sms.common.exception.ResourceNotFoundException;
import com.sms.common.tenant.SchemaInitializer;
import com.sms.school.dto.SchoolDto;
import com.sms.school.entity.AcademicYear;
import com.sms.school.entity.Notice;
import com.sms.school.entity.School;
import com.sms.school.repository.AcademicYearRepository;
import com.sms.school.repository.NoticeRepository;
import com.sms.school.repository.SchoolRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SchoolService {

    private final SchoolRepository       schoolRepo;
    private final NoticeRepository       noticeRepo;
    private final AcademicYearRepository ayRepo;
    private final SchemaInitializer      schemaInitializer;  // ← NEW: schema provisioning

    // ── SCHOOL CRUD ───────────────────────────────────────────────────────

    @Transactional
    public SchoolDto.SchoolResponse createSchool(SchoolDto.SchoolRequest req) {
        String code = req.getCode().toUpperCase().trim();
        if (schoolRepo.existsByCode(code))
            throw new BusinessException("School code '" + code + "' already exists", "CODE_EXISTS");

        School school = mapToSchool(new School(), req);
        school.setCode(code);
        school.setActive(true);
        School saved = schoolRepo.save(school);
        log.info("School created: {} [{}]", saved.getName(), saved.getCode());

        // ═══════════════════════════════════════════════════════════
        // MULTI-TENANCY: Provision database schemas for this school.
        // SchemaInitializer creates schemas in the school-service DB.
        // Note: student-service and fee-service schemas are created
        // lazily on first request (Hibernate ddl-auto: update).
        // ═══════════════════════════════════════════════════════════
        try {
            String schemaName = schemaInitializer.createSchemaIfAbsent(saved.getCode());
            log.info("Tenant schema provisioned: {} for school {}", schemaName, saved.getCode());
        } catch (Exception e) {
            // Schema creation failure is non-fatal for school record creation.
            // Operator can manually trigger schema creation via admin endpoint.
            log.error("Schema provisioning failed for school {}: {}", saved.getCode(), e.getMessage());
        }

        if (req.getCurrentAcademicYear() != null) {
            createDefaultAcademicYear(saved);
        }
        return toResponse(saved);
    }

    @Transactional
    public SchoolDto.SchoolResponse updateSchool(Long id, SchoolDto.SchoolRequest req) {
        School school = findSchoolById(id);
        mapToSchool(school, req);
        return toResponse(schoolRepo.save(school));
    }

    @Transactional(readOnly = true)
    public SchoolDto.SchoolResponse getSchool(Long id) {
        return toResponse(findSchoolById(id));
    }

    @Transactional(readOnly = true)
    public SchoolDto.SchoolResponse getSchoolByCode(String code) {
        School school = schoolRepo.findByCode(code.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("School", "code", code));
        return toResponse(school);
    }

    @Transactional(readOnly = true)
    public List<SchoolDto.SchoolResponse> getAllSchools() {
        return schoolRepo.findAll(Sort.by("name")).stream()
                .map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<SchoolDto.SchoolResponse> searchSchools(String q, Pageable pageable) {
        return schoolRepo.searchSchools(q, pageable).map(this::toResponse);
    }

    @Transactional
    public void toggleSchoolActive(Long id, boolean active) {
        School school = findSchoolById(id);
        school.setActive(active);
        schoolRepo.save(school);
        log.info("School {} {}", school.getCode(), active ? "activated" : "deactivated");
    }

    /**
     * Admin endpoint: manually provision schemas for an existing school.
     * Useful for migration of existing schools to multi-tenant setup.
     */
    @Transactional
    public String provisionSchema(Long schoolId) {
        School school = findSchoolById(schoolId);
        String schemaName = schemaInitializer.createSchemaIfAbsent(school.getCode());
        log.info("Schema manually provisioned: {} for school {}", schemaName, school.getCode());
        return schemaName;
    }

    /**
     * Admin endpoint: list all provisioned schemas.
     */
    public List<String> listProvisionedSchemas() {
        return schemaInitializer.listTenantSchemas();
    }

    // ── NOTICES ───────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Notice> getSchoolNotices(Long schoolId) {
        return noticeRepo.findBySchoolIdAndActiveTrueOrderByDisplayOrderAsc(schoolId);
    }

    @Transactional(readOnly = true)
    public List<Notice> getTickerNotices(Long schoolId) {
        return noticeRepo.findBySchoolIdAndShowInTickerTrueAndActiveTrueOrderByDisplayOrderAsc(schoolId);
    }

    @Transactional(readOnly = true)
    public List<Notice> getPublicNotices(Long schoolId) {
        return noticeRepo.findBySchoolIdAndActiveTrueOrderByDisplayOrderAsc(schoolId);
    }

    @Transactional
    public Notice createNotice(Notice notice) {
        return noticeRepo.save(notice);
    }

    // ── ACADEMIC YEARS ────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<AcademicYear> getAcademicYears(Long schoolId) {
        return ayRepo.findBySchoolIdAndActiveTrueOrderByStartDateDesc(schoolId);
    }

    @Transactional(readOnly = true)
    public AcademicYear getCurrentAcademicYear(Long schoolId) {
        return ayRepo.findBySchoolIdAndCurrentTrue(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "schoolId", schoolId));
    }

    // ── HELPERS ───────────────────────────────────────────────────────────

    private void createDefaultAcademicYear(School school) {
        String ay = school.getCurrentAcademicYear();
        if (ay == null) return;
        String[] parts = ay.split("-");
        if (parts.length < 2) return;
        int start = Integer.parseInt(parts[0]);
        AcademicYear academicYear = AcademicYear.builder()
                .schoolId(school.getId())
                .yearLabel(ay)
                .startDate(LocalDate.of(start, 4, 1))
                .endDate(LocalDate.of(start + 1, 3, 31))
                .current(true)
                .active(true)
                .build();
        ayRepo.save(academicYear);
    }

    private School mapToSchool(School s, SchoolDto.SchoolRequest r) {
        if (r.getName() != null)             s.setName(r.getName());
        if (r.getShortName() != null)        s.setShortName(r.getShortName());
        if (r.getTagline() != null)          s.setTagline(r.getTagline());
        if (r.getLogoUrl() != null)          s.setLogoUrl(r.getLogoUrl());
        if (r.getBannerUrl() != null)        s.setBannerUrl(r.getBannerUrl());
        if (r.getFaviconUrl() != null)       s.setFaviconUrl(r.getFaviconUrl());
        if (r.getAddress() != null)          s.setAddress(r.getAddress());
        if (r.getAddress2() != null)         s.setAddress2(r.getAddress2());
        if (r.getCity() != null)             s.setCity(r.getCity());
        if (r.getState() != null)            s.setState(r.getState());
        if (r.getPincode() != null)          s.setPincode(r.getPincode());
        if (r.getCountry() != null)          s.setCountry(r.getCountry());
        if (r.getPhone() != null)            s.setPhone(r.getPhone());
        if (r.getAlternatePhone() != null)   s.setAlternatePhone(r.getAlternatePhone());
        if (r.getEmail() != null)            s.setEmail(r.getEmail());
        if (r.getWebsite() != null)          s.setWebsite(r.getWebsite());
        if (r.getAffiliationBoard() != null) s.setAffiliationBoard(r.getAffiliationBoard());
        if (r.getAffiliationNumber() != null) s.setAffiliationNumber(r.getAffiliationNumber());
        if (r.getUdiseCode() != null)        s.setUdiseCode(r.getUdiseCode());
        if (r.getRegistrationNumber() != null) s.setRegistrationNumber(r.getRegistrationNumber());
        if (r.getEstablishedYear() != null)  s.setEstablishedYear(r.getEstablishedYear());
        if (r.getPrincipalName() != null)    s.setPrincipalName(r.getPrincipalName());
        if (r.getPrincipalPhone() != null)   s.setPrincipalPhone(r.getPrincipalPhone());
        if (r.getPrincipalEmail() != null)   s.setPrincipalEmail(r.getPrincipalEmail());
        if (r.getChairmanName() != null)     s.setChairmanName(r.getChairmanName());
        if (r.getTrustName() != null)        s.setTrustName(r.getTrustName());
        if (r.getPrimaryColor() != null)     s.setPrimaryColor(r.getPrimaryColor());
        if (r.getSecondaryColor() != null)   s.setSecondaryColor(r.getSecondaryColor());
        if (r.getAccentColor() != null)      s.setAccentColor(r.getAccentColor());
        if (r.getFontFamily() != null)       s.setFontFamily(r.getFontFamily());
        if (r.getCurrentAcademicYear() != null) s.setCurrentAcademicYear(r.getCurrentAcademicYear());
        if (r.getAcademicYearStartMonth() != null) s.setAcademicYearStartMonth(r.getAcademicYearStartMonth());
        if (r.getWorkingDaysPerWeek() != null) s.setWorkingDaysPerWeek(r.getWorkingDaysPerWeek());
        if (r.getWorkingDays() != null)      s.setWorkingDays(r.getWorkingDays());
        if (r.getSchoolTimingStart() != null) s.setSchoolTimingStart(r.getSchoolTimingStart());
        if (r.getSchoolTimingEnd() != null)   s.setSchoolTimingEnd(r.getSchoolTimingEnd());
        if (r.getDbHost() != null)     s.setDbHost(r.getDbHost().isBlank() ? null : r.getDbHost());
        if (r.getDbPort() != null)     s.setDbPort(r.getDbPort());
        if (r.getDbName() != null)     s.setDbName(r.getDbName().isBlank() ? null : r.getDbName());
        if (r.getDbUsername() != null) s.setDbUsername(r.getDbUsername().isBlank() ? null : r.getDbUsername());
        if (r.getDbPassword() != null && !r.getDbPassword().isBlank()) s.setDbPassword(r.getDbPassword());
        if (r.getCurrency() != null)       s.setCurrency(r.getCurrency());
        if (r.getCurrencySymbol() != null) s.setCurrencySymbol(r.getCurrencySymbol());
        if (r.getLateFineGraceDays() != null) s.setLateFineGraceDays(r.getLateFineGraceDays());
        if (r.getLateFinePerDay() != null)   s.setLateFinePerDay(r.getLateFinePerDay());
        if (r.getAdmissionNumberPrefix() != null) s.setAdmissionNumberPrefix(r.getAdmissionNumberPrefix());
        if (r.getAdmissionNumberFormat() != null) s.setAdmissionNumberFormat(r.getAdmissionNumberFormat());
        if (r.getFacebookUrl() != null)    s.setFacebookUrl(r.getFacebookUrl());
        if (r.getTwitterUrl() != null)     s.setTwitterUrl(r.getTwitterUrl());
        if (r.getYoutubeUrl() != null)     s.setYoutubeUrl(r.getYoutubeUrl());
        if (r.getInstagramUrl() != null)   s.setInstagramUrl(r.getInstagramUrl());
        if (r.getType() != null)             s.setType(r.getType());
        if (r.getCategory() != null)         s.setCategory(r.getCategory());
        if (r.getSubscriptionPlan() != null) s.setSubscriptionPlan(r.getSubscriptionPlan());
        if (r.getSubscriptionExpiresAt() != null) s.setSubscriptionExpiresAt(r.getSubscriptionExpiresAt());
        if (r.getMaxStudents() != null)      s.setMaxStudents(r.getMaxStudents());
        if (r.getMaxTeachers() != null)      s.setMaxTeachers(r.getMaxTeachers());
        return s;
    }

    private SchoolDto.SchoolResponse toResponse(School s) {
        return SchoolDto.SchoolResponse.builder()
                .id(s.getId()).code(s.getCode()).name(s.getName())
                .shortName(s.getShortName()).tagline(s.getTagline())
                .logoUrl(s.getLogoUrl()).bannerUrl(s.getBannerUrl())
                .address(s.getAddress()).address2(s.getAddress2())
                .city(s.getCity()).state(s.getState()).pincode(s.getPincode())
                .country(s.getCountry()).phone(s.getPhone()).email(s.getEmail())
                .website(s.getWebsite()).affiliationBoard(s.getAffiliationBoard())
                .affiliationNumber(s.getAffiliationNumber()).udiseCode(s.getUdiseCode())
                .establishedYear(s.getEstablishedYear() != null ? s.getEstablishedYear().toString() : null)
                .principalName(s.getPrincipalName()).principalPhone(s.getPrincipalPhone())
                .principalEmail(s.getPrincipalEmail()).chairmanName(s.getChairmanName())
                .trustName(s.getTrustName()).primaryColor(s.getPrimaryColor())
                .secondaryColor(s.getSecondaryColor()).accentColor(s.getAccentColor())
                .currentAcademicYear(s.getCurrentAcademicYear())
                .academicYearStartMonth(s.getAcademicYearStartMonth())
                .workingDaysPerWeek(s.getWorkingDaysPerWeek()).workingDays(s.getWorkingDays())
                .schoolTimingStart(s.getSchoolTimingStart()).schoolTimingEnd(s.getSchoolTimingEnd())
                .dbHost(s.getDbHost()).dbPort(s.getDbPort()).dbName(s.getDbName())
                .dbUsername(s.getDbUsername()).hasCustomDb(s.getDbHost() != null && !s.getDbHost().isBlank())
                .currency(s.getCurrency()).currencySymbol(s.getCurrencySymbol())
                .lateFineGraceDays(s.getLateFineGraceDays()).lateFinePerDay(s.getLateFinePerDay())
                .admissionNumberPrefix(s.getAdmissionNumberPrefix())
                .type(s.getType()).category(s.getCategory()).subscriptionPlan(s.getSubscriptionPlan())
                .subscriptionExpiresAt(s.getSubscriptionExpiresAt() != null ? s.getSubscriptionExpiresAt().toString() : null)
                .maxStudents(s.getMaxStudents()).maxTeachers(s.getMaxTeachers())
                .active(s.isActive())
                .createdAt(s.getCreatedAt() != null ? s.getCreatedAt().toString() : null)
                .updatedAt(s.getUpdatedAt() != null ? s.getUpdatedAt().toString() : null)
                .createdByAdminId(s.getCreatedByAdminId())
                .build();
    }

    private School findSchoolById(Long id) {
        return schoolRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("School", "id", id));
    }
}
