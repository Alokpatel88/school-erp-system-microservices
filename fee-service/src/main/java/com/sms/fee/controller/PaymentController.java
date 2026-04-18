package com.sms.fee.controller;
import com.sms.fee.dto.FeeDto;
import com.sms.fee.exception.ApiResponse;
import com.sms.fee.service.FeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List;
@RestController @RequestMapping("/api/payments")
@SecurityRequirement(name="bearerAuth") @Tag(name="Payments",description="Record and manage fee payments")
public class PaymentController {
    private final FeeService svc; public PaymentController(FeeService s){svc=s;}

    @PostMapping @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Record a fee payment — generates receipt automatically")
    public ResponseEntity<ApiResponse<FeeDto.PaymentResponse>> pay(
            @Valid @RequestBody FeeDto.PaymentRequest req, Authentication auth){
        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse.success("Payment recorded",svc.recordPayment(req,auth!=null?auth.getName():"system"))); }

    @PatchMapping("/{id}/refund") @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary="Refund a payment")
    public ResponseEntity<ApiResponse<FeeDto.PaymentResponse>> refund(
            @PathVariable Long id, @RequestParam String reason, Authentication auth){
        return ResponseEntity.ok(ApiResponse.success("Refunded",svc.refundPayment(id,reason,auth.getName()))); }

    @GetMapping("/student/{studentId}") @Operation(summary="All payments for a student")
    public ResponseEntity<ApiResponse<List<FeeDto.PaymentResponse>>> byStudent(@PathVariable Long studentId){
        return ResponseEntity.ok(ApiResponse.success(svc.getPaymentsByStudent(studentId))); }

    @GetMapping("/admission/{admNo}") @Operation(summary="All payments by admission number")
    public ResponseEntity<ApiResponse<List<FeeDto.PaymentResponse>>> byAdmission(@PathVariable String admNo){
        return ResponseEntity.ok(ApiResponse.success(svc.getPaymentsByAdmission(admNo))); }

    @GetMapping("/receipt/{receipt}") @Operation(summary="Find payment by receipt number")
    public ResponseEntity<ApiResponse<FeeDto.PaymentResponse>> byReceipt(@PathVariable String receipt){
        return ResponseEntity.ok(ApiResponse.success(svc.getByReceipt(receipt))); }

    @GetMapping("/collection/today") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Today's total fee collection")
    public ResponseEntity<ApiResponse<BigDecimal>> today(){
        return ResponseEntity.ok(ApiResponse.success(svc.getDailyCollection(LocalDate.now()))); }

    @GetMapping("/collection/daily") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    public ResponseEntity<ApiResponse<BigDecimal>> daily(
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date){
        return ResponseEntity.ok(ApiResponse.success(svc.getDailyCollection(date))); }

    @GetMapping("/collection/range") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Collection between two dates")
    public ResponseEntity<ApiResponse<BigDecimal>> range(
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){
        return ResponseEntity.ok(ApiResponse.success(svc.getCollectionBetween(from,to))); }
}
