package com.fixie.AttendanceAPIT2.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fixie.AttendanceAPIT2.dto.AttendanceRequest;
import com.fixie.AttendanceAPIT2.dto.AttendanceResponse;

import com.fixie.AttendanceAPIT2.dto.StandardApiResponse;
import com.fixie.AttendanceAPIT2.dto.MonthlySummaryResponse;
import com.fixie.AttendanceAPIT2.service.AttendanceService;

import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/attendance")
@RequiredArgsConstructor
@Validated
public class AttendanceController {
    private final AttendanceService attendanceService;

    /** 出勤登録 */
    @PostMapping
    public ResponseEntity<StandardApiResponse<AttendanceResponse>> createAttendance(
            @RequestBody @Valid AttendanceRequest request) {

        AttendanceResponse saved = attendanceService.registerAttendance(request);
        URI location = URI.create("/attendance/" + saved.getEmployeeId() + "/" + saved.getWorkDate());

        return ResponseEntity.created(location).body(
                new StandardApiResponse<>(
                        HttpStatus.CREATED.value(),
                        "出勤登録が成功しました。",
                        saved));
    }

    /** 出勤記録の承認（管理者のみ） */
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<StandardApiResponse<AttendanceResponse>> approveAttendance(@PathVariable Long id) {
        AttendanceResponse response = attendanceService.approveAttendance(id);
        return ResponseEntity.ok(
                new StandardApiResponse<>(
                        HttpStatus.OK.value(),
                        "出勤記録を承認しました。",
                        response));
    }

    /** 出勤記録の差し戻し（管理者のみ） */
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<StandardApiResponse<AttendanceResponse>> rejectAttendance(
            @PathVariable Long id,
            @RequestParam @NotBlank(message = "差し戻し理由は必須です") String reason) {

        AttendanceResponse response = attendanceService.rejectAttendance(id, reason);
        return ResponseEntity.ok(
                new StandardApiResponse<>(
                        HttpStatus.OK.value(),
                        "出勤記録を差し戻しました。",
                        response));
    }

    /** 勤怠一覧の取得（社員ID・部署・月指定でフィルタ） */
    @GetMapping
    public ResponseEntity<StandardApiResponse<List<AttendanceResponse>>> listAttendance(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "日付は 'YYYY-MM' の形式で入力してください") String workDate) {

        List<AttendanceResponse> list = attendanceService.listAttendance(employeeId, department, workDate);
        return ResponseEntity.ok(
                new StandardApiResponse<>(
                        HttpStatus.OK.value(),
                        "勤怠記録の取得に成功しました。",
                        list));
    }

    /** 月次サマリー取得 */
    @GetMapping("/summary/monthly")
    public ResponseEntity<StandardApiResponse<MonthlySummaryResponse>> getMonthlySummary(
            @RequestParam @NotNull(message = "社員番号は必須です") Long employeeId,
            @RequestParam @NotBlank(message = "月は必須です") @Pattern(regexp = "^[0-9]{4}-(0[1-9]|1[0-2])$", message = "月は 'yyyy-MM' の形式で入力してください（例: 2025-12）") String month) {

        MonthlySummaryResponse summary = attendanceService.getMonthlySummary(employeeId, month);
        return ResponseEntity.ok(
                new StandardApiResponse<>(
                        HttpStatus.OK.value(),
                        "月次サマリーの取得に成功しました。",
                        summary));
    }

}
