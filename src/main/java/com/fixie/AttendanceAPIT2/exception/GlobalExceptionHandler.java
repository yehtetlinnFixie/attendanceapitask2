package com.fixie.AttendanceAPIT2.exception;

import java.util.stream.Collectors;
import com.fixie.AttendanceAPIT2.dto.ErrorResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
// import org.springframework.web.bind.MissingServletRequestParameterException;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import tools.jackson.databind.exc.InvalidFormatException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors()
                .stream().map(e -> e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return new ErrorResponse(400, "入力値が不正です", msg);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleConstraint(ConstraintViolationException ex) {
        String msg = ex.getConstraintViolations().stream()
                .map(v -> v.getMessage()).collect(Collectors.joining(" / "));
        return new ErrorResponse(400, "入力値が不正です", msg);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleInvalidFormat(HttpMessageNotReadableException ex) {
        String msg = "入力フォーマットが不正です";
        if (ex.getCause() instanceof InvalidFormatException cause) {
            String type = cause.getTargetType().getSimpleName();
            if ("LocalDate".equals(type))
                msg = "日付フォーマットが不正です (yyyy-MM-dd)";
            if ("LocalTime".equals(type))
                msg = "時刻フォーマットが不正です (HH:mm)";
        }
        return new ErrorResponse(400, "入力値が不正です", msg);
    }

    @ExceptionHandler({
            EntityNotFoundException.class,
            NotFoundException.class,
            EmployeeNotFoundException.class
    })
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleNotFound(Exception ex) {
        return new ErrorResponse(404, "データが見つかりません", ex.getMessage());
    }

    @ExceptionHandler({
            IllegalStateException.class,
            IllegalArgumentException.class,
            BadRequestException.class
    })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleBadRequest(Exception ex) {
        return new ErrorResponse(400, "入力値が不正です", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleForbidden() {
        return new ErrorResponse(403, "アクセスが拒否されました", "この操作を実行する権限がありません");
    }

    @ExceptionHandler(AuthenticationCredentialsNotFoundException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse handleUnauthorized() {
        return new ErrorResponse(401, "認証が必要です", "ログインしてください");
    }

    /** 型変換エラー（例: employeeId に文字列が入った場合） */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String name = ex.getName(); // パラメータ名
        String message;
        String detail;

        if ("employeeId".equals(name)) {
            message = "不正な入力値です";
            detail = "社員IDは数値で入力してください。";
        } else {
            message = "パラメータ形式エラー";
            detail = String.format("パラメータ '%s' の形式が不正です。", name);
        }

        return new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                message,
                detail);
    }

    // /** 必須リクエストパラメータの欠如エラー */
    // @ExceptionHandler(MissingServletRequestParameterException.class)
    // @ResponseStatus(HttpStatus.BAD_REQUEST)
    // public ErrorResponse handleMissingServletRequestParameter(MissingServletRequestParameterException ex) {
    //     String paramName = ex.getParameterName();
    //     String message = "入力値が不正です";
    //     String detail = String.format("社員番号は必須です", paramName);

    //     return new ErrorResponse(
    //             HttpStatus.BAD_REQUEST.value(),
    //             message,
    //             detail);
    // }
}
