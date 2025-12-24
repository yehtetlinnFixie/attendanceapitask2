package com.fixie.AttendanceAPIT2.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class StandardApiResponse<T> {
    private int status;
    private String message;
    private T data;
}
