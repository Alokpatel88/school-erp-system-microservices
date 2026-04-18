package com.sms.school.repository;

import com.sms.school.entity.Notice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {
    List<Notice> findBySchoolIdAndActiveTrueOrderByDisplayOrderAsc(Long schoolId);
    List<Notice> findBySchoolIdAndShowInTickerTrueAndActiveTrueOrderByDisplayOrderAsc(Long schoolId);
}
