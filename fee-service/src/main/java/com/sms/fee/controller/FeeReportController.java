package com.sms.fee.controller;
import com.sms.fee.dto.FeeDto;
import com.sms.fee.exception.ApiResponse;
import com.sms.fee.service.FeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/fee-reports")
@SecurityRequirement(name="bearerAuth") @Tag(name="Fee Reports",description="Analytics, monthly reports, class-wise collection")
public class FeeReportController {
    private final FeeService svc; public FeeReportController(FeeService s){svc=s;}

    @GetMapping("/stats") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Overall fee statistics — total, collected, pending, status counts")
    public ResponseEntity<ApiResponse<FeeDto.FeeStats>> stats(
            @RequestParam(defaultValue="2025-26") String academicYear){
        return ResponseEntity.ok(ApiResponse.success(svc.getFeeStats(academicYear))); }

    @GetMapping("/monthly") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Month-wise collection report (April to March)")
    public ResponseEntity<ApiResponse<FeeDto.MonthlyReport>> monthly(
            @RequestParam(defaultValue="2025-26") String academicYear){
        return ResponseEntity.ok(ApiResponse.success(svc.getMonthlyReport(academicYear))); }

    @GetMapping("/class-wise") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Class-wise fee collection — total, paid, pending per class")
    public ResponseEntity<ApiResponse<List<FeeDto.ClassWiseReport>>> classWise(
            @RequestParam(defaultValue="2025-26") String academicYear,
            @RequestParam List<String> classes){
        return ResponseEntity.ok(ApiResponse.success(svc.getClassWiseReport(academicYear,classes))); }
}
