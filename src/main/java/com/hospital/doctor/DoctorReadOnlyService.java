package com.hospital.doctor;

import java.util.List;
import java.util.Optional;

/**
 * Focused read-only interface (ISP) for querying doctors and departments.
 */
public interface DoctorReadOnlyService {
    Optional<Doctor> findDoctorById(String doctorId);

    Doctor getDoctorByIdOrThrow(String doctorId);

    List<Doctor> findAllDoctors();

    List<Doctor> findActiveDoctors();

    List<Doctor> findDoctorsByDepartment(String departmentId);

    Optional<Department> findDepartmentById(String departmentId);

    Department getDepartmentByIdOrThrow(String departmentId);

    List<Department> findAllDepartments();
}
