package com.fixie.AttendanceAPIT2.service;

import org.springframework.stereotype.Service;

import com.fixie.AttendanceAPIT2.dto.AttendanceRequest;
import com.fixie.AttendanceAPIT2.dto.AttendanceResponse;
import com.fixie.AttendanceAPIT2.dto.MonthlySummaryResponse;
import com.fixie.AttendanceAPIT2.entity.Attendance;
import com.fixie.AttendanceAPIT2.entity.Employee;
import com.fixie.AttendanceAPIT2.exception.BadRequestException;
import com.fixie.AttendanceAPIT2.exception.EmployeeNotFoundException;
import com.fixie.AttendanceAPIT2.repository.AttendanceRepository;
import com.fixie.AttendanceAPIT2.exception.NotFoundException;
import com.fixie.AttendanceAPIT2.repository.EmployeeRepository;
import com.fixie.AttendanceAPIT2.entity.Attendance.Status;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;

    /** 出勤登録 */
    @Transactional
    public AttendanceResponse registerAttendance(AttendanceRequest request) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new EmployeeNotFoundException("社員IDが存在しません: " + request.getEmployeeId()));

        if (!request.getStartTime().isBefore(request.getEndTime())) {
            throw new BadRequestException("出勤時間は退勤時間より前でなければなりません。");
        }

        Attendance attendance = Attendance.builder()
                .employee(employee)
                .workDate(request.getWorkDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .note(request.getNote())
                .status(Status.PENDING)
                .build();

        return AttendanceResponse.fromEntity(attendanceRepository.save(attendance));
    }

    /** 承認処理 */
    @Transactional
    public AttendanceResponse approveAttendance(Long id) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("出勤記録が見つかりません (ID: " + id + ")"));

        if (attendance.getStatus() == Status.APPROVED) {
            throw new IllegalStateException("すでに承認済みです。");
        }

        attendance.setStatus(Status.APPROVED);
        attendance.setRejectReason(null);

        return AttendanceResponse.fromEntity(attendanceRepository.save(attendance));
    }

    /** 差し戻し処理 */
    @Transactional
    public AttendanceResponse rejectAttendance(Long id, String reason) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("出勤記録が見つかりません (ID: " + id + ")"));

        if (attendance.getStatus() == Status.REJECTED) {
            throw new IllegalStateException("すでに差し戻し済みです。");
        }

        attendance.setStatus(Status.REJECTED);
        attendance.setRejectReason(reason);

        return AttendanceResponse.fromEntity(attendanceRepository.save(attendance));
    }

    /** 勤怠一覧 (動的フィルタ対応) */
    public List<AttendanceResponse> listAttendance(Long employeeId, String department, String workDate) {
        String month = null;
        if (StringUtils.hasText(workDate)) {
            // Parse only valid YYYY-MM
            if (!workDate.matches("^\\d{4}-(0[1-9]|1[0-2])$")) {
                throw new BadRequestException("日付形式が不正です。'YYYY-MM' の形式で入力してください。");
            }
            try {
                YearMonth.parse(workDate); // validate format
                month = workDate;
            } catch (DateTimeParseException e) {
                throw new BadRequestException("月の形式が不正です。例: 2025-12");
            }
        }

        List<Attendance> result = attendanceRepository.findFiltered(employeeId, department, month);

        if (result.isEmpty()) {
            throw new NotFoundException("該当する勤怠データが見つかりませんでした。");
        }

        return result.stream()
                .map(AttendanceResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /** 月次勤怠サマリー */
    public MonthlySummaryResponse getMonthlySummary(Long employeeId, String monthParam) {
        if (employeeId == null) {
           throw new BadRequestException("社員番号は必須です。");
        }

        if (!StringUtils.hasText(monthParam)) {
            throw new BadRequestException("月は必須です。例: 2025-12");
        }

        YearMonth ym;
        try {
            ym = YearMonth.parse(monthParam);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("月の形式が正しくありません。YYYY-MM の形式で入力してください。");
        }

        if (!employeeRepository.existsById(employeeId)) {
            throw new NotFoundException("社員が見つかりません。ID: " + employeeId);
        }

        List<Object[]> result = attendanceRepository.calculateMonthlySummary(employeeId, ym.toString());

        if (result.isEmpty()) {
            throw new NotFoundException("該当する出勤記録がありません。社員番号: " + employeeId);
        }

        Object[] row = result.get(0);
        double totalHours = row[0] != null ? ((Number) row[0]).doubleValue() : 0;
        int workingDays = row[1] != null ? ((Number) row[1]).intValue() : 0;

        return new MonthlySummaryResponse(employeeId, ym.toString(), totalHours, workingDays);
    }
}
