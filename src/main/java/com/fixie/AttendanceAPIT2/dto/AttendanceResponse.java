package com.fixie.AttendanceAPIT2.dto;

import lombok.Data;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fixie.AttendanceAPIT2.entity.Attendance;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL) // <-- ignore null fields
@JsonPropertyOrder({ "社員番号", "勤務日", "出勤時間", "退勤時間", "勤務時間", "状態", "備考" })
public class AttendanceResponse {
    @JsonProperty("社員番号")
    private Long employeeId; // should be Long, since Employee.id is Long

    @JsonProperty("勤務日")
    private LocalDate workDate;

    @JsonProperty("出勤時間")
    private LocalTime startTime;

    @JsonProperty("退勤時間")
    private LocalTime endTime;

    @JsonProperty("状態")
    private String status;

    @JsonProperty("備考")
    private String note;

    @JsonProperty("勤務時間")
    private String hoursWorked;

    public static AttendanceResponse fromEntity(Attendance attendance) {
        AttendanceResponse res = new AttendanceResponse();

        // get employee ID correctly
        if (attendance.getEmployee() != null) {
            res.setEmployeeId(attendance.getEmployee().getId());
        }

        res.setWorkDate(attendance.getWorkDate());
        res.setStartTime(attendance.getStartTime());
        res.setEndTime(attendance.getEndTime());
        res.setStatus(attendance.getStatus().name());
        res.setNote(attendance.getNote());

        if (attendance.getStartTime() != null && attendance.getEndTime() != null) {
            Duration duration = Duration.between(attendance.getStartTime(), attendance.getEndTime());
            int hours = duration.toHoursPart();
            int minutes = duration.toMinutesPart();
            res.setHoursWorked(String.format("%dh %02dm", hours, minutes));
        }

        return res;
    }
}
