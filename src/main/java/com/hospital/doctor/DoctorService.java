package com.hospital.doctor;

import java.time.DayOfWeek;
import java.util.Map;

/**
 * Full Doctor & Department management service contract.
 */
public interface DoctorService extends DoctorReadOnlyService {
    Department createDepartment(String name, String description);

    Department setDepartmentActive(String departmentId, boolean active);

    Doctor addDoctor(String fullName, String departmentId, String specialization,
                     String phone, String email, double consultationFee,
                     int slotDurationMinutes, Map<DayOfWeek, WorkingHours> schedule);

    Doctor updateDoctor(String doctorId, String fullName, String departmentId, String specialization,
                        String phone, String email, double consultationFee,
                        int slotDurationMinutes, Map<DayOfWeek, WorkingHours> schedule);

    Doctor setDoctorActive(String doctorId, boolean active);
}
