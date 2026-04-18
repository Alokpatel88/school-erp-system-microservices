package com.sms.fee.controller;
import com.sms.fee.dto.FeeDto;
import com.sms.fee.entity.FeeLedger.PaymentStatus;
import com.sms.fee.exception.ApiResponse;
import com.sms.fee.service.FeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/fee-ledgers")
@SecurityRequirement(name="bearerAuth") @Tag(name="Fee Ledgers",description="Student fee records — assign, track, manage")
public class FeeLedgerController {
    private final FeeService svc; public FeeLedgerController(FeeService s){svc=s;}

    @PostMapping @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Create a fee ledger entry for a student")
    public ResponseEntity<ApiResponse<FeeDto.LedgerResponse>> create(@Valid @RequestBody FeeDto.LedgerRequest req){
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Created",svc.createLedger(req))); }

    @PostMapping("/assign") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Auto-assign all fee structures to a student")
    public ResponseEntity<ApiResponse<List<FeeDto.LedgerResponse>>> assign(@Valid @RequestBody FeeDto.AssignFeesRequest req){
        return ResponseEntity.ok(ApiResponse.success("Fees assigned",svc.assignFees(req))); }

    @GetMapping("/{id}") @Operation(summary="Get fee ledger by ID with payment history")
    public ResponseEntity<ApiResponse<FeeDto.LedgerResponse>> getById(@PathVariable Long id){
        return ResponseEntity.ok(ApiResponse.success(svc.getLedgerById(id))); }

    @GetMapping("/student/{studentId}/profile") @Operation(summary="Get complete fee profile for a student")
    public ResponseEntity<ApiResponse<FeeDto.StudentFeeProfile>> profile(
            @PathVariable Long studentId, @RequestParam(defaultValue="2025-26") String academicYear){
        return ResponseEntity.ok(ApiResponse.success(svc.getStudentFeeProfile(studentId,academicYear))); }

    @GetMapping("/admission/{admNo}/profile") @Operation(summary="Get fee profile by admission number or student name")
    public ResponseEntity<ApiResponse<FeeDto.StudentFeeProfile>> byAdmission(
            @PathVariable String admNo, @RequestParam(defaultValue="2025-26") String academicYear){
        return ResponseEntity.ok(ApiResponse.success(svc.getStudentFeeProfileByAdmission(admNo,academicYear))); }

    @GetMapping("/search") @Operation(summary="Search fee records by name or admission number")
    public ResponseEntity<ApiResponse<Page<FeeDto.LedgerSummary>>> search(
            @RequestParam String q, @RequestParam(defaultValue="2025-26") String academicYear,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="10") int size){
        return ResponseEntity.ok(ApiResponse.success(svc.searchLedgers(q,academicYear,PageRequest.of(page,size)))); }

    @GetMapping("/class/{className}") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER')")
    @Operation(summary="Fee records by class")
    public ResponseEntity<ApiResponse<Page<FeeDto.LedgerSummary>>> byClass(
            @PathVariable String className, @RequestParam(defaultValue="2025-26") String academicYear,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="40") int size){
        return ResponseEntity.ok(ApiResponse.success(svc.getLedgersByClass(className,academicYear,PageRequest.of(page,size)))); }

    @GetMapping("/class/{className}/section/{section}") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER')")
    public ResponseEntity<ApiResponse<Page<FeeDto.LedgerSummary>>> byClassSection(
            @PathVariable String className, @PathVariable String section,
            @RequestParam(defaultValue="2025-26") String academicYear,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="40") int size){
        return ResponseEntity.ok(ApiResponse.success(svc.getLedgersByClassAndSection(className,section,academicYear,PageRequest.of(page,size)))); }

    @GetMapping("/status/{status}") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Fee records by status: PENDING|PARTIAL|PAID|OVERDUE|WAIVED|CANCELLED")
    public ResponseEntity<ApiResponse<Page<FeeDto.LedgerSummary>>> byStatus(
            @PathVariable PaymentStatus status,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="10") int size){
        return ResponseEntity.ok(ApiResponse.success(svc.getLedgersByStatus(status,PageRequest.of(page,size)))); }

    @PatchMapping("/{id}/concession") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Apply concession/scholarship discount")
    public ResponseEntity<ApiResponse<FeeDto.LedgerResponse>> concession(
            @PathVariable Long id, @Valid @RequestBody FeeDto.ConcessionRequest req){
        return ResponseEntity.ok(ApiResponse.success("Concession applied",svc.applyConcession(id,req))); }

    @PatchMapping("/{id}/fine") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Add late fine")
    public ResponseEntity<ApiResponse<FeeDto.LedgerResponse>> fine(
            @PathVariable Long id, @Valid @RequestBody FeeDto.FineRequest req){
        return ResponseEntity.ok(ApiResponse.success("Fine applied",svc.applyFine(id,req))); }

    @PatchMapping("/{id}/waive") @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary="Waive fee (full waiver)")
    public ResponseEntity<ApiResponse<FeeDto.LedgerResponse>> waive(
            @PathVariable Long id, @RequestParam String reason){
        return ResponseEntity.ok(ApiResponse.success("Fee waived",svc.waiveFee(id,reason))); }

    @PatchMapping("/{id}/cancel") @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<FeeDto.LedgerResponse>> cancel(
            @PathVariable Long id, @RequestParam String reason){
        return ResponseEntity.ok(ApiResponse.success("Cancelled",svc.cancelLedger(id,reason))); }

    @PostMapping("/mark-overdue") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Mark all past-due records as OVERDUE")
    public ResponseEntity<ApiResponse<Integer>> markOverdue(){
        int c=svc.markOverdue(); return ResponseEntity.ok(ApiResponse.success(c+" records marked overdue",c)); }
}
