package com.fixie.AttendanceAPIT2.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AttendanceRequest {
    @NotNull(message = "社員番号は必須です")
    private Long employeeId;

    @NotNull(message = "勤務日は必須です")
    @PastOrPresent(message = "勤務日は未来の日付を指定できません")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate workDate;

    @NotNull(message = "出勤時間は必須です")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "退勤時間は必須です")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    @Size(max = 100, message = "備考は100文字以内で入力してください")
    private String note;
}
