package com.fixie.AttendanceAPIT2.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fixie.AttendanceAPIT2.entity.Employee;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

}
