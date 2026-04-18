package com.sms.student.controller;

import com.sms.student.dto.StudentDto;
import com.sms.student.entity.Student;
import com.sms.student.exception.ApiResponse;
import com.sms.student.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Students", description = "Student management with fee status")
public class StudentController {

    private final StudentService svc;
    public StudentController(StudentService svc) { this.svc = svc; }

    // ── Enroll ────────────────────────────────────────────────────────────
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary = "Enroll a new student")
    public ResponseEntity<ApiResponse<StudentDto.Response>> enroll(
            @Valid @RequestBody StudentDto.Request req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Student enrolled", svc.enroll(req)));
    }

    // ── Get by ID ─────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Get student by ID (includes fee summary)")
    public ResponseEntity<ApiResponse<StudentDto.Response>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(svc.getById(id)));
    }

    // ── Get by admission number ───────────────────────────────────────────
    @GetMapping("/admission/{admNo}")
    @Operation(summary = "Get student by admission number")
    public ResponseEntity<ApiResponse<StudentDto.Response>> getByAdmission(@PathVariable String admNo) {
        return ResponseEntity.ok(ApiResponse.success(svc.getByAdmissionNumber(admNo)));
    }

    // ── Search ────────────────────────────────────────────────────────────
    @GetMapping("/search")
    @Operation(summary = "Search students by name, phone, admission number or guardian name")
    public ResponseEntity<ApiResponse<Page<StudentDto.Summary>>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "2025-26") String academicYear,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                svc.search(q, academicYear, PageRequest.of(page, size, Sort.by("firstName")))));
    }

    // ── List all by academic year ─────────────────────────────────────────
    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER')")
    @Operation(summary = "List all students for an academic year")
    public ResponseEntity<ApiResponse<Page<StudentDto.Summary>>> getAll(
            @RequestParam(defaultValue = "2025-26") String academicYear,
            @RequestParam(defaultValue = "0")       int page,
            @RequestParam(defaultValue = "10")      int size,
            @RequestParam(defaultValue = "firstName") String sortBy,
            @RequestParam(defaultValue = "asc")     String dir) {
        Sort sort = dir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        return ResponseEntity.ok(ApiResponse.success(
                svc.getAll(academicYear, PageRequest.of(page, size, sort))));
    }

    // ── List by class ─────────────────────────────────────────────────────
    @GetMapping("/class/{className}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER')")
    @Operation(summary = "List students by class")
    public ResponseEntity<ApiResponse<Page<StudentDto.Summary>>> getByClass(
            @PathVariable String className,
            @RequestParam(defaultValue = "2025-26") String academicYear,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "40") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                svc.getByClass(className, academicYear, PageRequest.of(page, size, Sort.by("section","rollNumber")))));
    }

    // ── List by class + section ───────────────────────────────────────────
    @GetMapping("/class/{className}/section/{section}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER')")
    @Operation(summary = "List students by class and section")
    public ResponseEntity<ApiResponse<Page<StudentDto.Summary>>> getByClassAndSection(
            @PathVariable String className, @PathVariable String section,
            @RequestParam(defaultValue = "2025-26") String academicYear,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "40") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                svc.getByClassAndSection(className, section, academicYear, PageRequest.of(page, size, Sort.by("rollNumber")))));
    }

    // ── Fee defaulters ────────────────────────────────────────────────────
    @GetMapping("/defaulters")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary = "List fee defaulters (students with pending balance)")
    public ResponseEntity<ApiResponse<Page<StudentDto.Summary>>> getDefaulters(
            @RequestParam(defaultValue = "2025-26") String academicYear,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                svc.getDefaulters(academicYear, PageRequest.of(page, size))));
    }

    // ── Update ────────────────────────────────────────────────────────────
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary = "Update student details")
    public ResponseEntity<ApiResponse<StudentDto.Response>> update(
            @PathVariable Long id, @Valid @RequestBody StudentDto.Request req) {
        return ResponseEntity.ok(ApiResponse.success("Updated", svc.update(id, req)));
    }

    // ── Status ────────────────────────────────────────────────────────────
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary = "Change student status")
    public ResponseEntity<ApiResponse<StudentDto.Response>> updateStatus(
            @PathVariable Long id,
            @RequestParam Student.Status status,
            @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(ApiResponse.success("Status updated", svc.updateStatus(id, status, reason)));
    }

    // ── Fee summary update (called by fee-service) ────────────────────────
    @PatchMapping("/{id}/fee-summary")
    @Operation(summary = "Update fee summary for a student (called by fee-service)")
    public ResponseEntity<ApiResponse<Void>> updateFeeSummary(
            @PathVariable Long id,
            @RequestBody StudentDto.FeeSummaryUpdate update) {
        svc.updateFeeSummary(id, update);
        return ResponseEntity.ok(ApiResponse.success("Fee summary updated", null));
    }

    // ── Delete ────────────────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Delete student")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        svc.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Student deleted", null));
    }

    // ── Stats ─────────────────────────────────────────────────────────────
    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary = "Get student statistics including fee defaulters")
    public ResponseEntity<ApiResponse<StudentDto.Stats>> getStats(
            @RequestParam(defaultValue = "2025-26") String academicYear) {
        return ResponseEntity.ok(ApiResponse.success(svc.getStats(academicYear)));
    }

    // ── Metadata ─────────────────────────────────────────────────────────
    @GetMapping("/classes")
    @Operation(summary = "Get all class names for an academic year")
    public ResponseEntity<ApiResponse<List<String>>> getClasses(
            @RequestParam(defaultValue = "2025-26") String academicYear) {
        return ResponseEntity.ok(ApiResponse.success(svc.getClasses(academicYear)));
    }

    @GetMapping("/classes/{className}/sections")
    @Operation(summary = "Get all sections for a class")
    public ResponseEntity<ApiResponse<List<String>>> getSections(
            @PathVariable String className,
            @RequestParam(defaultValue = "2025-26") String academicYear) {
        return ResponseEntity.ok(ApiResponse.success(svc.getSections(className, academicYear)));
    }
}
