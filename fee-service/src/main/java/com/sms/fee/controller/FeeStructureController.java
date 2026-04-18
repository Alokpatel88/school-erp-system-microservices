package com.sms.fee.controller;
import com.sms.fee.dto.FeeDto;
import com.sms.fee.exception.ApiResponse;
import com.sms.fee.service.FeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.*; import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/fee-structures")
@SecurityRequirement(name="bearerAuth") @Tag(name="Fee Structures")
public class FeeStructureController {
    private final FeeService svc; public FeeStructureController(FeeService s){svc=s;}

    @PostMapping @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    @Operation(summary="Create fee structure")
    public ResponseEntity<ApiResponse<FeeDto.StructureResponse>> create(@Valid @RequestBody FeeDto.StructureRequest req){
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Created",svc.createStructure(req))); }

    @PutMapping("/{id}") @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    public ResponseEntity<ApiResponse<FeeDto.StructureResponse>> update(@PathVariable Long id, @Valid @RequestBody FeeDto.StructureRequest req){
        return ResponseEntity.ok(ApiResponse.success("Updated",svc.updateStructure(id,req))); }

    @DeleteMapping("/{id}") @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable Long id){
        svc.deactivateStructure(id); return ResponseEntity.ok(ApiResponse.success("Deactivated",null)); }

    @GetMapping @Operation(summary="List all structures for academic year")
    public ResponseEntity<ApiResponse<Page<FeeDto.StructureResponse>>> getAll(
            @RequestParam(defaultValue="2025-26") String academicYear,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="50") int size){
        return ResponseEntity.ok(ApiResponse.success(svc.getAllStructures(academicYear,PageRequest.of(page,size)))); }

    @GetMapping("/class/{className}") @Operation(summary="Get structures for a class")
    public ResponseEntity<ApiResponse<List<FeeDto.StructureResponse>>> byClass(
            @PathVariable String className, @RequestParam(defaultValue="2025-26") String academicYear){
        return ResponseEntity.ok(ApiResponse.success(svc.getStructuresByClassAndYear(className,academicYear))); }
}
