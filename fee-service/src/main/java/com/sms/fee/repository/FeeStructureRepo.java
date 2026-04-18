package com.sms.fee.repository;
import com.sms.fee.entity.FeeStructure;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
@Repository
public interface FeeStructureRepo extends JpaRepository<FeeStructure, Long> {
    List<FeeStructure> findByClassNameAndAcademicYearAndActiveTrue(String cn, String ay);
    List<FeeStructure> findByAcademicYearAndActiveTrue(String ay);
    boolean existsByClassNameAndAcademicYearAndFeeTypeAndFrequency(String cn, String ay, FeeStructure.FeeType ft, FeeStructure.Frequency fr);
    Page<FeeStructure> findByAcademicYearAndActiveTrue(String ay, Pageable p);
}
