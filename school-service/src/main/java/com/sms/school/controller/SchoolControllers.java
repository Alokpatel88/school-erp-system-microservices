package com.sms.school.controller;

import com.sms.common.response.ApiResponse;
import com.sms.school.dto.SchoolDto;
import com.sms.school.entity.AcademicYear;
import com.sms.school.entity.Notice;
import com.sms.school.service.SchoolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class SchoolControllers {

    private final SchoolService svc;

    // ── School ────────────────────────────────────────────────────────────

    @PostMapping("/api/school")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Tag(name = "Schools") @Operation(summary = "Create school + provision tenant schemas")
    public ResponseEntity<ApiResponse<SchoolDto.SchoolResponse>> create(
            @Valid @RequestBody SchoolDto.SchoolRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("School created", svc.createSchool(req)));
    }

    @PutMapping("/api/school/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Tag(name = "Schools") @Operation(summary = "Update school")
    public ResponseEntity<ApiResponse<SchoolDto.SchoolResponse>> update(
            @PathVariable Long id, @Valid @RequestBody SchoolDto.SchoolRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Updated", svc.updateSchool(id, req)));
    }

    @GetMapping("/api/school/{id}")
    @Tag(name = "Schools") @Operation(summary = "Get school by ID")
    public ResponseEntity<ApiResponse<SchoolDto.SchoolResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(svc.getSchool(id)));
    }

    @GetMapping("/api/school/code/{code}")
    @Tag(name = "Schools") @Operation(summary = "Get school by code (public)")
    public ResponseEntity<ApiResponse<SchoolDto.SchoolResponse>> getByCode(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.success(svc.getSchoolByCode(code)));
    }

    @GetMapping("/api/school")
    @Tag(name = "Schools") @Operation(summary = "List all schools")
    public ResponseEntity<ApiResponse<List<SchoolDto.SchoolResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(svc.getAllSchools()));
    }

    @GetMapping("/api/school/search")
    @Tag(name = "Schools") @Operation(summary = "Search schools")
    public ResponseEntity<ApiResponse<Page<SchoolDto.SchoolResponse>>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                svc.searchSchools(q, PageRequest.of(page, size, Sort.by("name")))));
    }

    @PatchMapping("/api/school/{id}/activate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Tag(name = "Schools") @Operation(summary = "Activate school")
    public ResponseEntity<ApiResponse<Void>> activate(@PathVariable Long id) {
        svc.toggleSchoolActive(id, true);
        return ResponseEntity.ok(ApiResponse.success("Activated", null));
    }

    @PatchMapping("/api/school/{id}/deactivate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Tag(name = "Schools") @Operation(summary = "Deactivate school")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable Long id) {
        svc.toggleSchoolActive(id, false);
        return ResponseEntity.ok(ApiResponse.success("Deactivated", null));
    }

    // ── Multi-tenancy Admin endpoints ─────────────────────────────────────

    @PostMapping("/api/school/{id}/provision-schema")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Tag(name = "Multi-Tenancy Admin") @Operation(summary = "Manually provision DB schema for a school")
    public ResponseEntity<ApiResponse<String>> provisionSchema(@PathVariable Long id) {
        String schemaName = svc.provisionSchema(id);
        return ResponseEntity.ok(ApiResponse.success("Schema provisioned", schemaName));
    }

    @GetMapping("/api/school/admin/schemas")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Tag(name = "Multi-Tenancy Admin") @Operation(summary = "List all provisioned tenant schemas")
    public ResponseEntity<ApiResponse<List<String>>> listSchemas() {
        return ResponseEntity.ok(ApiResponse.success(svc.listProvisionedSchemas()));
    }

    // ── Notices ───────────────────────────────────────────────────────────

    @PostMapping("/api/notice")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Tag(name = "Notices") @Operation(summary = "Create notice")
    public ResponseEntity<ApiResponse<Notice>> createNotice(@RequestBody Notice notice) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Created", svc.createNotice(notice)));
    }

    @GetMapping("/api/notice/school/{schoolId}")
    @Tag(name = "Notices") @Operation(summary = "Get school notices")
    public ResponseEntity<ApiResponse<List<Notice>>> getNotices(@PathVariable Long schoolId) {
        return ResponseEntity.ok(ApiResponse.success(svc.getSchoolNotices(schoolId)));
    }

    @GetMapping("/api/notice/school/{schoolId}/ticker")
    @Tag(name = "Notices") @Operation(summary = "Get ticker notices (public)")
    public ResponseEntity<ApiResponse<List<Notice>>> getTicker(@PathVariable Long schoolId) {
        return ResponseEntity.ok(ApiResponse.success(svc.getTickerNotices(schoolId)));
    }

    @GetMapping("/api/notice/school/{schoolId}/public")
    @Tag(name = "Notices") @Operation(summary = "Get public notices")
    public ResponseEntity<ApiResponse<List<Notice>>> getPublic(@PathVariable Long schoolId) {
        return ResponseEntity.ok(ApiResponse.success(svc.getPublicNotices(schoolId)));
    }

    // ── Academic Years ────────────────────────────────────────────────────

    @GetMapping("/api/academic-years/school/{schoolId}")
    @Tag(name = "Academic Years") @Operation(summary = "Get academic years for school")
    public ResponseEntity<ApiResponse<List<AcademicYear>>> getYears(@PathVariable Long schoolId) {
        return ResponseEntity.ok(ApiResponse.success(svc.getAcademicYears(schoolId)));
    }

    @GetMapping("/api/academic-years/school/{schoolId}/current")
    @Tag(name = "Academic Years") @Operation(summary = "Get current academic year")
    public ResponseEntity<ApiResponse<AcademicYear>> getCurrent(@PathVariable Long schoolId) {
        return ResponseEntity.ok(ApiResponse.success(svc.getCurrentAcademicYear(schoolId)));
    }
}
