package com.hospital.doctor;

import com.hospital.auth.Permission;
import com.hospital.auth.PermissionChecker;
import com.hospital.auth.UserSession;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Proxy Pattern (Structural, Bonus):
 * Protection Proxy wrapping {@link DoctorService} to enforce RBAC before modifying doctors or departments.
 */
public class SecuredDoctorServiceProxy implements DoctorService {
    private final DoctorService delegate;
    private final UserSession session;

    public SecuredDoctorServiceProxy(DoctorService delegate, UserSession session) {
        this.delegate = delegate;
        this.session = session;
    }

    @Override
    public Department createDepartment(String name, String description) {
        PermissionChecker.requirePermission(session, Permission.MANAGE_DEPARTMENTS, "create a department");
        return delegate.createDepartment(name, description);
    }

    @Override
    public Department setDepartmentActive(String departmentId, boolean active) {
        PermissionChecker.requirePermission(session, Permission.MANAGE_DEPARTMENTS, "change department status");
        return delegate.setDepartmentActive(departmentId, active);
    }

    @Override
    public Doctor addDoctor(String fullName, String departmentId, String specialization,
                            String phone, String email, double consultationFee,
                            int slotDurationMinutes, Map<DayOfWeek, WorkingHours> schedule) {
        PermissionChecker.requirePermission(session, Permission.MANAGE_DOCTORS, "add a new doctor");
        return delegate.addDoctor(fullName, departmentId, specialization, phone, email,
                consultationFee, slotDurationMinutes, schedule);
    }

    @Override
    public Doctor updateDoctor(String doctorId, String fullName, String departmentId, String specialization,
                               String phone, String email, double consultationFee,
                               int slotDurationMinutes, Map<DayOfWeek, WorkingHours> schedule) {
        PermissionChecker.requirePermission(session, Permission.MANAGE_DOCTORS, "update doctor details");
        return delegate.updateDoctor(doctorId, fullName, departmentId, specialization, phone, email,
                consultationFee, slotDurationMinutes, schedule);
    }

    @Override
    public Doctor setDoctorActive(String doctorId, boolean active) {
        PermissionChecker.requirePermission(session, Permission.MANAGE_DOCTORS, "activate or deactivate a doctor");
        return delegate.setDoctorActive(doctorId, active);
    }

    @Override
    public Optional<Doctor> findDoctorById(String doctorId) {
        return delegate.findDoctorById(doctorId);
    }

    @Override
    public Doctor getDoctorByIdOrThrow(String doctorId) {
        return delegate.getDoctorByIdOrThrow(doctorId);
    }

    @Override
    public List<Doctor> findAllDoctors() {
        return delegate.findAllDoctors();
    }

    @Override
    public List<Doctor> findActiveDoctors() {
        return delegate.findActiveDoctors();
    }

    @Override
    public List<Doctor> findDoctorsByDepartment(String departmentId) {
        return delegate.findDoctorsByDepartment(departmentId);
    }

    @Override
    public Optional<Department> findDepartmentById(String departmentId) {
        return delegate.findDepartmentById(departmentId);
    }

    @Override
    public Department getDepartmentByIdOrThrow(String departmentId) {
        return delegate.getDepartmentByIdOrThrow(departmentId);
    }

    @Override
    public List<Department> findAllDepartments() {
        return delegate.findAllDepartments();
    }
}
