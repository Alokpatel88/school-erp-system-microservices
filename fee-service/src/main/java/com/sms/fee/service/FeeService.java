package com.sms.fee.service;

import com.sms.fee.client.StudentFeignClient;
import com.sms.fee.client.dto.FeeSummaryRequest;
import com.sms.fee.dto.FeeDto;
import com.sms.fee.entity.*;
import com.sms.fee.entity.FeeLedger.PaymentStatus;
import com.sms.fee.repository.FeeStructureRepo;
import com.sms.fee.repository.FeeLedgerRepo;
import com.sms.fee.repository.PaymentRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.TextStyle;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * Core business logic for fee management.
 *
 * UPGRADED:
 *  - RestTemplate replaced with StudentFeignClient (OpenFeign + Eureka + Resilience4j)
 *  - syncStudentFeeSummary now uses type-safe Feign call with fallback
 *  - All RuntimeException throws now carry descriptive messages
 */
@Service
public class FeeService {

    private static final Logger log = LoggerFactory.getLogger(FeeService.class);
    private static final AtomicLong RECEIPT_SEQ = new AtomicLong(1000);

    private final FeeStructureRepo   structureRepo;
    private final FeeLedgerRepo      ledgerRepo;
    private final PaymentRepo        paymentRepo;
    private final StudentFeignClient studentClient; // ← Feign replaces RestTemplate

    public FeeService(FeeStructureRepo sr, FeeLedgerRepo lr,
                      PaymentRepo pr, StudentFeignClient studentClient) {
        this.structureRepo  = sr;
        this.ledgerRepo     = lr;
        this.paymentRepo    = pr;
        this.studentClient  = studentClient;
    }

    // ════════════════════════════════════════════════════════
    // FEE STRUCTURES
    // ════════════════════════════════════════════════════════

    @Transactional
    public FeeDto.StructureResponse createStructure(FeeDto.StructureRequest req) {
        if (structureRepo.existsByClassNameAndAcademicYearAndFeeTypeAndFrequency(
                req.getClassName(), req.getAcademicYear(), req.getFeeType(),
                req.getFrequency() != null ? req.getFrequency() : FeeStructure.Frequency.ANNUAL)) {
            throw new RuntimeException("Fee structure already exists for " +
                    req.getClassName() + "/" + req.getFeeType() + "/" + req.getFrequency());
        }
        FeeStructure fs = FeeStructure.builder()
                .className(req.getClassName())
                .academicYear(req.getAcademicYear())
                .feeType(req.getFeeType())
                .amount(req.getAmount())
                .description(req.getDescription())
                .frequency(req.getFrequency() != null ? req.getFrequency() : FeeStructure.Frequency.ANNUAL)
                .installments(req.getInstallments())
                .notes(req.getNotes())
                .active(true)
                .build();
        return toStructureResponse(structureRepo.save(fs));
    }

    @Transactional
    public FeeDto.StructureResponse updateStructure(Long id, FeeDto.StructureRequest req) {
        FeeStructure fs = structureRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Fee structure not found: " + id));
        fs.setAmount(req.getAmount());
        fs.setDescription(req.getDescription());
        fs.setNotes(req.getNotes());
        return toStructureResponse(structureRepo.save(fs));
    }

    @Transactional
    public void deactivateStructure(Long id) {
        FeeStructure fs = structureRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Fee structure not found: " + id));
        fs.setActive(false);
        structureRepo.save(fs);
    }

    @Transactional(readOnly = true)
    public List<FeeDto.StructureResponse> getStructuresByClassAndYear(String cn, String ay) {
        return structureRepo.findByClassNameAndAcademicYearAndActiveTrue(cn, ay)
                .stream().map(this::toStructureResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<FeeDto.StructureResponse> getAllStructures(String ay, Pageable p) {
        return structureRepo.findByAcademicYearAndActiveTrue(ay, p).map(this::toStructureResponse);
    }

    // ════════════════════════════════════════════════════════
    // FEE LEDGER (ASSIGN / CREATE)
    // ════════════════════════════════════════════════════════

    @Transactional
    public FeeDto.LedgerResponse createLedger(FeeDto.LedgerRequest req) {
        FeeLedger fl = buildLedger(req);
        FeeLedger saved = ledgerRepo.save(fl);
        syncStudentFeeSummary(saved.getStudentId(), saved.getAcademicYear());
        log.info("Ledger created for student {} - {} {}", req.getAdmissionNumber(), req.getFeeType(), req.getTerm());
        return toLedgerResponse(saved, false);
    }

    /**
     * Auto-assign all fee structures for a student.
     * MONTHLY fees → one entry per month.
     * ANNUAL / ONE_TIME → single entry.
     */
    @Transactional
    public List<FeeDto.LedgerResponse> assignFees(FeeDto.AssignFeesRequest req) {
        List<FeeStructure> structures = structureRepo
                .findByClassNameAndAcademicYearAndActiveTrue(req.getClassName(), req.getAcademicYear());

        List<FeeLedger> created = new ArrayList<>();

        for (FeeStructure fs : structures) {
            if (fs.getFrequency() == FeeStructure.Frequency.MONTHLY && req.isGenerateMonthly()) {
                int fromM = req.getFromMonth() != null ? req.getFromMonth() : 4; // April
                int toM   = req.getToMonth()   != null ? req.getToMonth()   : 3; // March
                int yr    = req.getForYear()    != null ? req.getForYear()   : LocalDate.now().getYear();

                List<int[]> months = getMonthRange(fromM, toM, yr);
                for (int[] m : months) {
                    String term = Month.of(m[0]).getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + "-" + m[1];
                    LocalDate dueDate = req.getStartDueDate() != null
                            ? req.getStartDueDate().withMonth(m[0]).withYear(m[1])
                            : LocalDate.of(m[1], m[0], 10);

                    created.add(FeeLedger.builder()
                            .studentId(req.getStudentId())
                            .admissionNumber(req.getAdmissionNumber())
                            .studentName(req.getStudentName())
                            .className(req.getClassName())
                            .section(req.getSection())
                            .academicYear(req.getAcademicYear())
                            .feeType(fs.getFeeType())
                            .frequency(fs.getFrequency())
                            .term(term)
                            .month(m[0])
                            .year(m[1])
                            .feeAmount(fs.getAmount())
                            .dueDate(dueDate)
                            .status(PaymentStatus.PENDING)
                            .build());
                }
            } else {
                String term = fs.getFrequency() == FeeStructure.Frequency.ANNUAL
                        ? req.getAcademicYear()
                        : fs.getFrequency().name() + "-" + req.getAcademicYear();
                LocalDate dueDate = req.getStartDueDate() != null
                        ? req.getStartDueDate()
                        : LocalDate.now().withDayOfMonth(10);

                created.add(FeeLedger.builder()
                        .studentId(req.getStudentId())
                        .admissionNumber(req.getAdmissionNumber())
                        .studentName(req.getStudentName())
                        .className(req.getClassName())
                        .section(req.getSection())
                        .academicYear(req.getAcademicYear())
                        .feeType(fs.getFeeType())
                        .frequency(fs.getFrequency())
                        .term(term)
                        .feeAmount(fs.getAmount())
                        .dueDate(dueDate)
                        .status(PaymentStatus.PENDING)
                        .build());
            }
        }

        List<FeeLedger> saved = ledgerRepo.saveAll(created);
        syncStudentFeeSummary(req.getStudentId(), req.getAcademicYear());
        log.info("Assigned {} fee entries for student {}", saved.size(), req.getAdmissionNumber());
        return saved.stream().map(fl -> toLedgerResponse(fl, false)).collect(Collectors.toList());
    }

    // ════════════════════════════════════════════════════════
    // FEE LEDGER (READ)
    // ════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public FeeDto.LedgerResponse getLedgerById(Long id) {
        FeeLedger fl = ledgerRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Fee ledger not found: " + id));
        return toLedgerResponse(fl, true);
    }

    @Transactional(readOnly = true)
    public FeeDto.StudentFeeProfile getStudentFeeProfile(Long studentId, String academicYear) {
        List<FeeLedger> ledgers = ledgerRepo.findByStudentIdAndAcademicYear(studentId, academicYear);
        return buildStudentProfile(studentId, academicYear, ledgers);
    }

    @Transactional(readOnly = true)
    public FeeDto.StudentFeeProfile getStudentFeeProfileByAdmission(String admNo, String academicYear) {
        List<FeeLedger> all = ledgerRepo.findByAdmissionNumberOrderByDueDateDesc(admNo);
        List<FeeLedger> filtered = all.stream()
                .filter(fl -> fl.getAcademicYear().equals(academicYear))
                .collect(Collectors.toList());
        Long studentId = filtered.isEmpty() ? null : filtered.get(0).getStudentId();
        return buildStudentProfile(studentId, academicYear, filtered);
    }

    @Transactional(readOnly = true)
    public Page<FeeDto.LedgerSummary> getLedgersByClass(String className, String ay, Pageable p) {
        return ledgerRepo.findByClassNameAndAcademicYear(className, ay, p).map(this::toLedgerSummary);
    }

    @Transactional(readOnly = true)
    public Page<FeeDto.LedgerSummary> getLedgersByClassAndSection(String cn, String sec, String ay, Pageable p) {
        return ledgerRepo.findByClassNameAndSectionAndAcademicYear(cn, sec, ay, p).map(this::toLedgerSummary);
    }

    @Transactional(readOnly = true)
    public Page<FeeDto.LedgerSummary> getLedgersByStatus(PaymentStatus status, Pageable p) {
        return ledgerRepo.findByStatus(status, p).map(this::toLedgerSummary);
    }

    @Transactional(readOnly = true)
    public Page<FeeDto.LedgerSummary> searchLedgers(String q, String ay, Pageable p) {
        return ledgerRepo.search(q, ay, p).map(this::toLedgerSummary);
    }

    // ════════════════════════════════════════════════════════
    // PAYMENT
    // ════════════════════════════════════════════════════════

    @Transactional
    public FeeDto.PaymentResponse recordPayment(FeeDto.PaymentRequest req, String collectedBy) {
        FeeLedger fl = ledgerRepo.findById(req.getFeeLedgerId())
                .orElseThrow(() -> new RuntimeException("Fee record not found: " + req.getFeeLedgerId()));

        if (fl.getStatus() == PaymentStatus.PAID)
            throw new RuntimeException("Fee is already fully paid");
        if (fl.getStatus() == PaymentStatus.CANCELLED || fl.getStatus() == PaymentStatus.WAIVED)
            throw new RuntimeException("Cannot pay " + fl.getStatus() + " fee");

        BigDecimal balance = fl.getBalance();
        if (req.getAmount().compareTo(balance) > 0)
            throw new RuntimeException("Amount ₹" + req.getAmount() + " exceeds balance ₹" + balance);

        Payment payment = Payment.builder()
                .receiptNumber(generateReceiptNumber())
                .feeLedger(fl)
                .studentId(fl.getStudentId())
                .admissionNumber(fl.getAdmissionNumber())
                .studentName(fl.getStudentName())
                .className(fl.getClassName())
                .academicYear(fl.getAcademicYear())
                .amount(req.getAmount())
                .paymentMode(req.getPaymentMode())
                .paymentDate(req.getPaymentDate())
                .transactionId(req.getTransactionId())
                .chequeNumber(req.getChequeNumber())
                .chequeDate(req.getChequeDate())
                .bankName(req.getBankName())
                .utrNumber(req.getUtrNumber())
                .collectedBy(collectedBy)
                .status(Payment.PaymentStatus.SUCCESS)
                .remarks(req.getRemarks())
                .build();

        paymentRepo.save(payment);

        fl.setPaidAmount(fl.getPaidAmount().add(req.getAmount()));
        fl.setLastPaymentDate(req.getPaymentDate());
        updateLedgerStatus(fl);
        ledgerRepo.save(fl);

        syncStudentFeeSummary(fl.getStudentId(), fl.getAcademicYear());

        log.info("Payment {} recorded: ₹{} for student {}", payment.getReceiptNumber(), req.getAmount(), fl.getAdmissionNumber());
        return toPaymentResponse(payment);
    }

    @Transactional
    public FeeDto.PaymentResponse refundPayment(Long paymentId, String reason, String by) {
        Payment p = paymentRepo.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));
        if (p.getStatus() != Payment.PaymentStatus.SUCCESS)
            throw new RuntimeException("Only SUCCESS payments can be refunded");

        p.setStatus(Payment.PaymentStatus.REFUNDED);
        p.setCancelReason(reason);
        p.setCancelledAt(LocalDateTime.now());

        FeeLedger fl = p.getFeeLedger();
        fl.setPaidAmount(fl.getPaidAmount().subtract(p.getAmount()));
        if (fl.getPaidAmount().compareTo(BigDecimal.ZERO) < 0)
            fl.setPaidAmount(BigDecimal.ZERO);
        updateLedgerStatus(fl);
        ledgerRepo.save(fl);

        syncStudentFeeSummary(fl.getStudentId(), fl.getAcademicYear());
        log.info("Payment {} refunded: ₹{}", p.getReceiptNumber(), p.getAmount());
        return toPaymentResponse(paymentRepo.save(p));
    }

    @Transactional(readOnly = true)
    public List<FeeDto.PaymentResponse> getPaymentsByStudent(Long studentId) {
        return paymentRepo.findByStudentIdOrderByPaymentDateDesc(studentId)
                .stream().map(this::toPaymentResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FeeDto.PaymentResponse> getPaymentsByAdmission(String admNo) {
        return paymentRepo.findByAdmissionNumberOrderByPaymentDateDesc(admNo)
                .stream().map(this::toPaymentResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FeeDto.PaymentResponse getByReceipt(String receipt) {
        Payment p = paymentRepo.findByReceiptNumber(receipt)
                .orElseThrow(() -> new RuntimeException("Receipt not found: " + receipt));
        return toPaymentResponse(p);
    }

    @Transactional(readOnly = true)
    public BigDecimal getDailyCollection(LocalDate date) {
        BigDecimal r = paymentRepo.dailyCollection(date);
        return r != null ? r : BigDecimal.ZERO;
    }

    @Transactional(readOnly = true)
    public BigDecimal getCollectionBetween(LocalDate from, LocalDate to) {
        BigDecimal r = paymentRepo.collectionBetween(from, to);
        return r != null ? r : BigDecimal.ZERO;
    }

    // ════════════════════════════════════════════════════════
    // CONCESSION / FINE / WAIVE
    // ════════════════════════════════════════════════════════

    @Transactional
    public FeeDto.LedgerResponse applyConcession(Long ledgerId, FeeDto.ConcessionRequest req) {
        FeeLedger fl = findLedger(ledgerId);
        fl.setConcession(req.getAmount());
        fl.setConcessionReason(req.getReason());
        updateLedgerStatus(fl);
        syncStudentFeeSummary(fl.getStudentId(), fl.getAcademicYear());
        return toLedgerResponse(ledgerRepo.save(fl), false);
    }

    @Transactional
    public FeeDto.LedgerResponse applyFine(Long ledgerId, FeeDto.FineRequest req) {
        FeeLedger fl = findLedger(ledgerId);
        fl.setLateFine(fl.getLateFine().add(req.getAmount()));
        updateLedgerStatus(fl);
        syncStudentFeeSummary(fl.getStudentId(), fl.getAcademicYear());
        return toLedgerResponse(ledgerRepo.save(fl), false);
    }

    @Transactional
    public FeeDto.LedgerResponse waiveFee(Long ledgerId, String reason) {
        FeeLedger fl = findLedger(ledgerId);
        fl.setStatus(PaymentStatus.WAIVED);
        fl.setRemarks(reason);
        syncStudentFeeSummary(fl.getStudentId(), fl.getAcademicYear());
        return toLedgerResponse(ledgerRepo.save(fl), false);
    }

    @Transactional
    public FeeDto.LedgerResponse cancelLedger(Long ledgerId, String reason) {
        FeeLedger fl = findLedger(ledgerId);
        fl.setStatus(PaymentStatus.CANCELLED);
        fl.setRemarks(reason);
        syncStudentFeeSummary(fl.getStudentId(), fl.getAcademicYear());
        return toLedgerResponse(ledgerRepo.save(fl), false);
    }

    // ════════════════════════════════════════════════════════
    // OVERDUE PROCESSING
    // ════════════════════════════════════════════════════════

    @Transactional
    public int markOverdue() {
        List<FeeLedger> list = ledgerRepo.findByDueDateBeforeAndStatusIn(
                LocalDate.now(),
                List.of(PaymentStatus.PENDING, PaymentStatus.PARTIAL));
        list.forEach(fl -> fl.setStatus(PaymentStatus.OVERDUE));
        ledgerRepo.saveAll(list);
        log.info("Marked {} ledgers as OVERDUE", list.size());
        return list.size();
    }

    // ════════════════════════════════════════════════════════
    // REPORTS
    // ════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public FeeDto.FeeStats getFeeStats(String academicYear) {
        FeeDto.FeeStats s = new FeeDto.FeeStats();
        s.setAcademicYear(academicYear);
        BigDecimal total      = nvl(ledgerRepo.totalFeesByYear(academicYear));
        BigDecimal collected  = nvl(ledgerRepo.totalCollectedByYear(academicYear));
        BigDecimal pending    = nvl(ledgerRepo.totalPendingByYear(academicYear));
        BigDecimal concession = nvl(ledgerRepo.totalConcessionByYear(academicYear));
        BigDecimal lateFine   = nvl(ledgerRepo.totalLateFineByYear(academicYear));
        s.setTotalFees(total);
        s.setTotalCollected(collected);
        s.setTotalPending(pending);
        s.setTotalConcession(concession);
        s.setTotalLateFine(lateFine);
        s.setTotalLedgers(
                ledgerRepo.countByAcademicYearAndStatus(academicYear, PaymentStatus.PENDING)
                + ledgerRepo.countByAcademicYearAndStatus(academicYear, PaymentStatus.PAID)
                + ledgerRepo.countByAcademicYearAndStatus(academicYear, PaymentStatus.OVERDUE)
                + ledgerRepo.countByAcademicYearAndStatus(academicYear, PaymentStatus.PARTIAL));
        s.setPaidCount(ledgerRepo.countByAcademicYearAndStatus(academicYear, PaymentStatus.PAID));
        s.setPendingCount(ledgerRepo.countByAcademicYearAndStatus(academicYear, PaymentStatus.PENDING));
        s.setOverdueCount(ledgerRepo.countByAcademicYearAndStatus(academicYear, PaymentStatus.OVERDUE));
        s.setPartialCount(ledgerRepo.countByAcademicYearAndStatus(academicYear, PaymentStatus.PARTIAL));
        s.setWaivedCount(ledgerRepo.countByAcademicYearAndStatus(academicYear, PaymentStatus.WAIVED));
        s.setCollectionPercent(total.compareTo(BigDecimal.ZERO) > 0
                ? collected.divide(total, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue()
                : 0.0);
        return s;
    }

    @Transactional(readOnly = true)
    public FeeDto.MonthlyReport getMonthlyReport(String academicYear) {
        List<Object[]> raw = paymentRepo.monthlyCollectionByYear(academicYear);
        Map<String, BigDecimal> byMonth = new LinkedHashMap<>();
        for (Object[] r : raw) {
            String key = r[1] + "-" + r[0];
            byMonth.put(key, (BigDecimal) r[2]);
        }

        List<FeeDto.MonthlyData> months = new ArrayList<>();
        int[] order = {4,5,6,7,8,9,10,11,12,1,2,3};
        String[] parts = academicYear.split("-");
        int startYear = Integer.parseInt(parts[0]);

        for (int m : order) {
            int yr = m >= 4 ? startYear : startYear + 1;
            String key = yr + "-" + m;
            FeeDto.MonthlyData md = new FeeDto.MonthlyData();
            md.setMonth(m);
            md.setYear(yr);
            md.setMonthName(Month.of(m).getDisplayName(TextStyle.FULL, Locale.ENGLISH));
            md.setCollected(byMonth.getOrDefault(key, BigDecimal.ZERO));
            months.add(md);
        }

        FeeDto.MonthlyReport report = new FeeDto.MonthlyReport();
        report.setAcademicYear(academicYear);
        report.setMonths(months);
        report.setTotalAnnual(months.stream().map(FeeDto.MonthlyData::getCollected)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return report;
    }

    @Transactional(readOnly = true)
    public List<FeeDto.ClassWiseReport> getClassWiseReport(String academicYear, List<String> classes) {
        return classes.stream().map(cn -> {
            FeeDto.ClassWiseReport r = new FeeDto.ClassWiseReport();
            r.setClassName(cn);
            r.setAcademicYear(academicYear);
            BigDecimal total     = nvl(ledgerRepo.totalFeesByClass(cn, academicYear));
            BigDecimal collected = nvl(ledgerRepo.totalCollectedByClass(cn, academicYear));
            r.setTotalFees(total);
            r.setCollected(collected);
            r.setPending(total.subtract(collected));
            r.setPaidStudents(ledgerRepo.countByClassNameAndAcademicYearAndStatus(cn, academicYear, PaymentStatus.PAID));
            r.setPendingStudents(ledgerRepo.countByClassNameAndAcademicYearAndStatus(cn, academicYear, PaymentStatus.PENDING));
            r.setOverdueStudents(ledgerRepo.countByClassNameAndAcademicYearAndStatus(cn, academicYear, PaymentStatus.OVERDUE));
            r.setCollectionPercent(total.compareTo(BigDecimal.ZERO) > 0
                    ? collected.divide(total, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue()
                    : 0.0);
            return r;
        }).collect(Collectors.toList());
    }

    // ════════════════════════════════════════════════════════
    // INTERNAL HELPERS
    // ════════════════════════════════════════════════════════

    private void updateLedgerStatus(FeeLedger fl) {
        BigDecimal balance = fl.getBalance();
        if (balance.compareTo(BigDecimal.ZERO) <= 0) {
            fl.setStatus(PaymentStatus.PAID);
        } else if (fl.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            fl.setStatus(fl.getDueDate().isBefore(LocalDate.now())
                    ? PaymentStatus.OVERDUE : PaymentStatus.PARTIAL);
        } else if (fl.getDueDate().isBefore(LocalDate.now())) {
            fl.setStatus(PaymentStatus.OVERDUE);
        }
    }

    /**
     * Pushes updated fee totals to student-service via Feign client.
     * If student-service is down, the fallback silently logs the issue
     * without propagating the error — the ledger is still saved correctly.
     */
    private void syncStudentFeeSummary(Long studentId, String academicYear) {
        try {
            BigDecimal due     = nvl(ledgerRepo.totalDueByStudentAndYear(studentId, academicYear));
            BigDecimal paid    = nvl(ledgerRepo.totalPaidByStudentAndYear(studentId, academicYear));
            BigDecimal balance = nvl(ledgerRepo.totalBalanceByStudent(studentId));

            FeeSummaryRequest request = FeeSummaryRequest.builder()
                    .totalFeesDue(due)
                    .totalFeesPaid(paid)
                    .totalFeesBalance(balance)
                    .build();

            // Type-safe Feign call (no URL string, no manual HttpEntity, no type tokens)
            studentClient.updateFeeSummary(studentId, request);

        } catch (Exception ex) {
            // Feign fallback already logged it; this is a belt-and-suspenders log
            log.warn("syncStudentFeeSummary: could not sync for student {}: {}", studentId, ex.getMessage());
        }
    }

    private String generateReceiptNumber() {
        String date = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        return "RCP/" + date + "/" + String.format("%05d", RECEIPT_SEQ.getAndIncrement());
    }

    private FeeLedger buildLedger(FeeDto.LedgerRequest req) {
        return FeeLedger.builder()
                .studentId(req.getStudentId())
                .admissionNumber(req.getAdmissionNumber())
                .studentName(req.getStudentName())
                .className(req.getClassName())
                .section(req.getSection())
                .academicYear(req.getAcademicYear())
                .feeType(req.getFeeType())
                .frequency(req.getFrequency())
                .term(req.getTerm())
                .month(req.getMonth())
                .year(req.getYear())
                .feeAmount(req.getFeeAmount())
                .concession(req.getConcession() != null ? req.getConcession() : BigDecimal.ZERO)
                .lateFine(req.getLateFine() != null ? req.getLateFine() : BigDecimal.ZERO)
                .dueDate(req.getDueDate())
                .remarks(req.getRemarks())
                .concessionReason(req.getConcessionReason())
                .status(PaymentStatus.PENDING)
                .build();
    }

    private FeeLedger findLedger(Long id) {
        return ledgerRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Fee record not found: " + id));
    }

    private BigDecimal nvl(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }

    private List<int[]> getMonthRange(int fromMonth, int toMonth, int year) {
        List<int[]> months = new ArrayList<>();
        int m = fromMonth, y = year;
        while (true) {
            months.add(new int[]{m, y});
            if (m == toMonth && y == (m >= 4 ? year : year + 1)) break;
            m++;
            if (m > 12) { m = 1; y++; }
            if (months.size() > 12) break;
        }
        return months;
    }

    private FeeDto.StudentFeeProfile buildStudentProfile(Long studentId, String ay, List<FeeLedger> ledgers) {
        FeeDto.StudentFeeProfile profile = new FeeDto.StudentFeeProfile();
        profile.setStudentId(studentId);
        profile.setAcademicYear(ay);
        if (!ledgers.isEmpty()) {
            FeeLedger first = ledgers.get(0);
            profile.setAdmissionNumber(first.getAdmissionNumber());
            profile.setStudentName(first.getStudentName());
            profile.setClassName(first.getClassName());
            profile.setSection(first.getSection());
        }
        profile.setTotalFeesDue(ledgers.stream().map(FeeLedger::getNetPayable).reduce(BigDecimal.ZERO, BigDecimal::add));
        profile.setTotalPaid(ledgers.stream().map(FeeLedger::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
        profile.setTotalBalance(ledgers.stream().map(FeeLedger::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add));
        profile.setTotalConcession(ledgers.stream().map(FeeLedger::getConcession).reduce(BigDecimal.ZERO, BigDecimal::add));
        profile.setTotalLateFine(ledgers.stream().map(FeeLedger::getLateFine).reduce(BigDecimal.ZERO, BigDecimal::add));
        profile.setTotalRecords(ledgers.size());
        profile.setPaidCount((int) ledgers.stream().filter(f -> f.getStatus() == PaymentStatus.PAID).count());
        profile.setPendingCount((int) ledgers.stream().filter(f -> f.getStatus() == PaymentStatus.PENDING).count());
        profile.setOverdueCount((int) ledgers.stream().filter(f -> f.getStatus() == PaymentStatus.OVERDUE).count());
        profile.setPartialCount((int) ledgers.stream().filter(f -> f.getStatus() == PaymentStatus.PARTIAL).count());
        profile.setLedgers(ledgers.stream().map(fl -> toLedgerResponse(fl, false)).collect(Collectors.toList()));
        return profile;
    }

    // ── Mappers ──────────────────────────────────────────────────────────

    private FeeDto.StructureResponse toStructureResponse(FeeStructure fs) {
        FeeDto.StructureResponse r = new FeeDto.StructureResponse();
        r.setId(fs.getId()); r.setClassName(fs.getClassName());
        r.setAcademicYear(fs.getAcademicYear()); r.setFeeType(fs.getFeeType());
        r.setAmount(fs.getAmount()); r.setDescription(fs.getDescription());
        r.setFrequency(fs.getFrequency()); r.setInstallments(fs.getInstallments());
        r.setActive(fs.isActive()); r.setNotes(fs.getNotes());
        r.setCreatedAt(fs.getCreatedAt());
        return r;
    }

    FeeDto.LedgerResponse toLedgerResponse(FeeLedger fl, boolean withPayments) {
        FeeDto.LedgerResponse r = new FeeDto.LedgerResponse();
        r.setId(fl.getId()); r.setStudentId(fl.getStudentId());
        r.setAdmissionNumber(fl.getAdmissionNumber()); r.setStudentName(fl.getStudentName());
        r.setClassName(fl.getClassName()); r.setSection(fl.getSection());
        r.setAcademicYear(fl.getAcademicYear()); r.setFeeType(fl.getFeeType());
        r.setFrequency(fl.getFrequency()); r.setTerm(fl.getTerm());
        r.setMonth(fl.getMonth()); r.setYear(fl.getYear());
        r.setFeeAmount(fl.getFeeAmount()); r.setConcession(fl.getConcession());
        r.setLateFine(fl.getLateFine()); r.setNetPayable(fl.getNetPayable());
        r.setPaidAmount(fl.getPaidAmount()); r.setBalance(fl.getBalance());
        r.setDueDate(fl.getDueDate()); r.setLastPaymentDate(fl.getLastPaymentDate());
        r.setStatus(fl.getStatus()); r.setRemarks(fl.getRemarks());
        r.setConcessionReason(fl.getConcessionReason());
        r.setCreatedAt(fl.getCreatedAt()); r.setUpdatedAt(fl.getUpdatedAt());
        if (withPayments) {
            r.setPayments(paymentRepo.findByFeeLedgerIdOrderByPaymentDateDesc(fl.getId())
                    .stream().map(this::toPaymentResponse).collect(Collectors.toList()));
        }
        return r;
    }

    private FeeDto.LedgerSummary toLedgerSummary(FeeLedger fl) {
        FeeDto.LedgerSummary s = new FeeDto.LedgerSummary();
        s.setId(fl.getId()); s.setAdmissionNumber(fl.getAdmissionNumber());
        s.setStudentName(fl.getStudentName()); s.setClassName(fl.getClassName());
        s.setSection(fl.getSection()); s.setFeeType(fl.getFeeType());
        s.setTerm(fl.getTerm()); s.setFeeAmount(fl.getFeeAmount());
        s.setNetPayable(fl.getNetPayable()); s.setPaidAmount(fl.getPaidAmount());
        s.setBalance(fl.getBalance()); s.setDueDate(fl.getDueDate());
        s.setStatus(fl.getStatus());
        return s;
    }

    FeeDto.PaymentResponse toPaymentResponse(Payment p) {
        FeeDto.PaymentResponse r = new FeeDto.PaymentResponse();
        r.setId(p.getId()); r.setReceiptNumber(p.getReceiptNumber());
        r.setFeeLedgerId(p.getFeeLedger() != null ? p.getFeeLedger().getId() : null);
        r.setStudentId(p.getStudentId()); r.setAdmissionNumber(p.getAdmissionNumber());
        r.setStudentName(p.getStudentName()); r.setClassName(p.getClassName());
        r.setAcademicYear(p.getAcademicYear()); r.setAmount(p.getAmount());
        r.setPaymentMode(p.getPaymentMode()); r.setPaymentDate(p.getPaymentDate());
        r.setTransactionId(p.getTransactionId()); r.setChequeNumber(p.getChequeNumber());
        r.setBankName(p.getBankName()); r.setUtrNumber(p.getUtrNumber());
        r.setCollectedBy(p.getCollectedBy()); r.setStatus(p.getStatus());
        r.setRemarks(p.getRemarks()); r.setCreatedAt(p.getCreatedAt());
        return r;
    }
}
