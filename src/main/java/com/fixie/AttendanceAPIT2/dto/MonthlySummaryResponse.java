package com.fixie.AttendanceAPIT2.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MonthlySummaryResponse {
    private Long employeeId;
    private String month;
    private double totalHours;
    private int workingDays;

}
