package com.fixie.AttendanceAPIT2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

import com.fixie.AttendanceAPIT2.entity.Attendance;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
  @Query("""
      SELECT a FROM Attendance a
      WHERE (:employeeId IS NULL OR a.employee.id = :employeeId)
        AND (:department IS NULL OR a.employee.department = :department)
        AND (:month IS NULL OR FUNCTION('DATE_FORMAT', a.workDate, '%Y-%m') = :month)
      """)
  List<Attendance> findFiltered(
      @Param("employeeId") Long employeeId,
      @Param("department") String department,
      @Param("month") String month);

  @Query(value = """
      SELECT
          COALESCE(SUM(TIMESTAMPDIFF(HOUR, a.start_time, a.end_time)), 0),
          COUNT(a.id)
      FROM attendance a
      WHERE a.employee_id = :employeeId
        AND DATE_FORMAT(a.work_date, '%Y-%m') = :month
      """, nativeQuery = true)
  List<Object[]> calculateMonthlySummary(
      @Param("employeeId") Long employeeId,
      @Param("month") String month);
}