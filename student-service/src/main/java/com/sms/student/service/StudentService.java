package com.sms.student.service;

import com.sms.common.exception.BusinessException;
import com.sms.common.exception.ResourceNotFoundException;
import com.sms.common.tenant.TenantContext;
import com.sms.student.dto.StudentDto;
import com.sms.student.entity.Student;
import com.sms.student.repository.StudentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
public class StudentService {

    private final StudentRepository repo;

    public StudentService(StudentRepository repo) { this.repo = repo; }

    // ── Enroll ────────────────────────────────────────────────────────────
    @Transactional
    public StudentDto.Response enroll(StudentDto.Request req) {
        if (req.getEmail() != null && repo.existsByEmail(req.getEmail()))
            throw new BusinessException("Email already registered: " + req.getEmail(), "EMAIL_EXISTS");

        Student s = Student.builder()
                .admissionNumber(generateAdmissionNumber(req.getClassName(), req.getAcademicYear()))
                .firstName(req.getFirstName())
                .middleName(req.getMiddleName())
                .lastName(req.getLastName())
                .dateOfBirth(req.getDateOfBirth())
                .gender(req.getGender())
                .email(req.getEmail())
                .phone(req.getPhone())
                .address(req.getAddress())
                .city(req.getCity())
                .pincode(req.getPincode())
                .className(req.getClassName())
                .section(req.getSection())
                .academicYear(req.getAcademicYear())
                .rollNumber(req.getRollNumber())
                .guardianName(req.getGuardianName())
                .guardianPhone(req.getGuardianPhone())
                .guardianEmail(req.getGuardianEmail())
                .guardianRelation(req.getGuardianRelation())
                .guardianOccupation(req.getGuardianOccupation())
                .admissionDate(req.getAdmissionDate() != null ? req.getAdmissionDate() : LocalDate.now())
                .status(Student.Status.ACTIVE)
                .build();

        Student saved = repo.save(s);
        log.info("Student enrolled: {} [{}] in tenant: {}",
                saved.getFullName(), saved.getAdmissionNumber(), TenantContext.getCurrentTenant());
        return toResponse(saved);
    }

    // ── Get by ID ─────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public StudentDto.Response getById(Long id) {
        return toResponse(findById(id));
    }

    // ── Get by admission number ───────────────────────────────────────────
    @Transactional(readOnly = true)
    public StudentDto.Response getByAdmissionNumber(String admNo) {
        Student s = repo.findByAdmissionNumber(admNo)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "admissionNumber", admNo));
        return toResponse(s);
    }

    // ── Search ────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public Page<StudentDto.Summary> search(String query, String academicYear, Pageable pageable) {
        return repo.search(query, academicYear, pageable).map(this::toSummary);
    }

    // ── List all ──────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public Page<StudentDto.Summary> getAll(String academicYear, Pageable pageable) {
        return repo.findByAcademicYear(academicYear, pageable).map(this::toSummary);
    }

    // ── List by class ─────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public Page<StudentDto.Summary> getByClass(String className, String academicYear, Pageable pageable) {
        return repo.findByClassNameAndAcademicYear(className, academicYear, pageable).map(this::toSummary);
    }

    // ── List by class + section ───────────────────────────────────────────
    @Transactional(readOnly = true)
    public Page<StudentDto.Summary> getByClassAndSection(String className, String section,
                                                          String academicYear, Pageable pageable) {
        return repo.findByClassNameAndSectionAndAcademicYear(className, section, academicYear, pageable)
                .map(this::toSummary);
    }

    // ── Fee defaulters ────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public Page<StudentDto.Summary> getDefaulters(String academicYear, Pageable pageable) {
        return repo.findDefaulters(academicYear, pageable).map(this::toSummary);
    }

    // ── Update ────────────────────────────────────────────────────────────
    @Transactional
    public StudentDto.Response update(Long id, StudentDto.Request req) {
        Student s = findById(id);
        s.setFirstName(req.getFirstName());
        s.setMiddleName(req.getMiddleName());
        s.setLastName(req.getLastName());
        s.setDateOfBirth(req.getDateOfBirth());
        s.setGender(req.getGender());
        s.setEmail(req.getEmail());
        s.setPhone(req.getPhone());
        s.setAddress(req.getAddress());
        s.setCity(req.getCity());
        s.setPincode(req.getPincode());
        s.setClassName(req.getClassName());
        s.setSection(req.getSection());
        s.setRollNumber(req.getRollNumber());
        s.setGuardianName(req.getGuardianName());
        s.setGuardianPhone(req.getGuardianPhone());
        s.setGuardianEmail(req.getGuardianEmail());
        s.setGuardianRelation(req.getGuardianRelation());
        s.setGuardianOccupation(req.getGuardianOccupation());
        return toResponse(repo.save(s));
    }

    // ── Update status ─────────────────────────────────────────────────────
    @Transactional
    public StudentDto.Response updateStatus(Long id, Student.Status status, String reason) {
        Student s = findById(id);
        s.setStatus(status);
        if (status == Student.Status.TRANSFERRED || status == Student.Status.GRADUATED) {
            s.setLeavingDate(LocalDate.now());
            s.setLeavingReason(reason);
        }
        return toResponse(repo.save(s));
    }

    // ── Update fee summary (called by fee-service via Feign) ──────────────
    @Transactional
    public void updateFeeSummary(Long studentId, StudentDto.FeeSummaryUpdate update) {
        repo.updateFeeSummary(
                studentId,
                update.getTotalFeesDue(),
                update.getTotalFeesPaid(),
                update.getTotalFeesBalance()
        );
        log.debug("Fee summary updated for student {} in tenant: {}",
                studentId, TenantContext.getCurrentTenant());
    }

    // ── Delete ────────────────────────────────────────────────────────────
    @Transactional
    public void delete(Long id) {
        repo.delete(findById(id));
    }

    // ── Stats ─────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public StudentDto.Stats getStats(String academicYear) {
        StudentDto.Stats stats = new StudentDto.Stats();
        stats.setTotalStudents(
                repo.countByAcademicYearAndStatus(academicYear, Student.Status.ACTIVE)
                + repo.countByAcademicYearAndStatus(academicYear, Student.Status.INACTIVE));
        stats.setActiveStudents(repo.countByAcademicYearAndStatus(academicYear, Student.Status.ACTIVE));
        stats.setInactiveStudents(repo.countByAcademicYearAndStatus(academicYear, Student.Status.INACTIVE));
        stats.setGraduated(repo.countByAcademicYearAndStatus(academicYear, Student.Status.GRADUATED));
        stats.setTransferred(repo.countByAcademicYearAndStatus(academicYear, Student.Status.TRANSFERRED));
        stats.setFeeDefaulters(repo.countByAcademicYearAndFeeDefaulterTrue(academicYear));
        return stats;
    }

    // ── Metadata ──────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<String> getClasses(String academicYear) {
        return repo.findDistinctClasses(academicYear);
    }

    @Transactional(readOnly = true)
    public List<String> getSections(String className, String academicYear) {
        return repo.findDistinctSections(className, academicYear);
    }

    // ── Helpers ───────────────────────────────────────────────────────────
    public Student findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "id", id));
    }

    /**
     * Tenant-scoped admission number generation.
     *
     * Format: {SCHOOL_PREFIX}/{YEAR}/{CLASS}/{SEQ}
     * e.g.:   LFPS/2025/10/0042
     *
     * Sequence is per-tenant (scoped to the current schema's student table),
     * so two schools never collide even with same class/year.
     */
    private String generateAdmissionNumber(String className, String academicYear) {
        // Extract school prefix from tenant schema: school_lfps_delhi → LFPS
        String tenant = TenantContext.getCurrentTenant();
        String prefix = extractSchoolPrefix(tenant);

        String year = academicYear.replace("-", "").substring(0, 4);
        String cls  = className.replaceAll("[^A-Za-z0-9]", "").toUpperCase();

        // Count uses tenant-scoped repo (search_path is already set) — no collision across schools
        long seq = repo.countByAcademicYear(academicYear) + 1;

        return String.format("%s/%s/%s/%04d", prefix, year, cls, seq);
    }

    private String extractSchoolPrefix(String schemaName) {
        if (schemaName == null || !schemaName.startsWith("school_")) return "SMS";
        String rest = schemaName.substring("school_".length());
        // Take first segment: school_lfps_delhi → LFPS
        String first = rest.split("_")[0].toUpperCase();
        return first.length() > 8 ? first.substring(0, 8) : first;
    }

    private StudentDto.Response toResponse(Student s) {
        StudentDto.Response r = new StudentDto.Response();
        r.setId(s.getId()); r.setAdmissionNumber(s.getAdmissionNumber());
        r.setFirstName(s.getFirstName()); r.setMiddleName(s.getMiddleName());
        r.setLastName(s.getLastName()); r.setFullName(s.getFullName());
        r.setDateOfBirth(s.getDateOfBirth()); r.setGender(s.getGender());
        r.setEmail(s.getEmail()); r.setPhone(s.getPhone());
        r.setAddress(s.getAddress()); r.setCity(s.getCity()); r.setPincode(s.getPincode());
        r.setClassName(s.getClassName()); r.setSection(s.getSection());
        r.setAcademicYear(s.getAcademicYear()); r.setRollNumber(s.getRollNumber());
        r.setGuardianName(s.getGuardianName()); r.setGuardianPhone(s.getGuardianPhone());
        r.setGuardianEmail(s.getGuardianEmail()); r.setGuardianRelation(s.getGuardianRelation());
        r.setGuardianOccupation(s.getGuardianOccupation());
        r.setTotalFeesDue(s.getTotalFeesDue()); r.setTotalFeesPaid(s.getTotalFeesPaid());
        r.setTotalFeesBalance(s.getTotalFeesBalance()); r.setFeeDefaulter(s.isFeeDefaulter());
        r.setStatus(s.getStatus()); r.setAdmissionDate(s.getAdmissionDate());
        r.setLeavingDate(s.getLeavingDate()); r.setCreatedAt(s.getCreatedAt()); r.setUpdatedAt(s.getUpdatedAt());
        return r;
    }

    public StudentDto.Summary toSummary(Student s) {
        StudentDto.Summary sum = new StudentDto.Summary();
        sum.setId(s.getId()); sum.setAdmissionNumber(s.getAdmissionNumber());
        sum.setFullName(s.getFullName()); sum.setClassName(s.getClassName());
        sum.setSection(s.getSection()); sum.setAcademicYear(s.getAcademicYear());
        sum.setGuardianPhone(s.getGuardianPhone());
        sum.setTotalFeesDue(s.getTotalFeesDue()); sum.setTotalFeesPaid(s.getTotalFeesPaid());
        sum.setTotalFeesBalance(s.getTotalFeesBalance()); sum.setFeeDefaulter(s.isFeeDefaulter());
        sum.setStatus(s.getStatus());
        return sum;
    }
}
