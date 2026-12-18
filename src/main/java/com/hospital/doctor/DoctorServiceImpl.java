package com.hospital.doctor;

import com.hospital.auth.UserSession;
import com.hospital.core.HospitalEventBus;
import com.hospital.exception.ValidationException;
import com.hospital.persistence.Repository;
import com.hospital.util.HospitalEvent;
import com.hospital.util.IdGenerator;
import com.hospital.util.ValidationUtil;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Core Doctor & Department Management service implementation (SRP, DIP).
 */
public class DoctorServiceImpl implements DoctorService {
    private final Repository<Doctor, String> doctorRepository;
    private final Repository<Department, String> departmentRepository;
    private final HospitalEventBus eventBus;
    private final UserSession session;

    public DoctorServiceImpl(Repository<Doctor, String> doctorRepository,
                             Repository<Department, String> departmentRepository,
                             HospitalEventBus eventBus,
                             UserSession session) {
        this.doctorRepository = doctorRepository;
        this.departmentRepository = departmentRepository;
        this.eventBus = eventBus;
        this.session = session;
    }

    @Override
    public Department createDepartment(String name, String description) {
        String cleanName = ValidationUtil.requireNonBlank(name, "Department name");
        boolean duplicate = !departmentRepository.findBy(
                d -> d.getName() != null && d.getName().equalsIgnoreCase(cleanName)
        ).isEmpty();
        if (duplicate) {
            throw new ValidationException("Department '" + cleanName + "' already exists.");
        }
        List<String> ids = departmentRepository.findAll().stream()
                .map(Department::getId)
                .collect(Collectors.toList());
        String id = IdGenerator.nextId("DEP", ids);
        Department department = new Department(id, cleanName,
                description == null ? "" : description.trim(), true);
        return departmentRepository.save(department);
    }

    @Override
    public Department setDepartmentActive(String departmentId, boolean active) {
        Department dept = getDepartmentByIdOrThrow(departmentId);
        dept.setActive(active);
        return departmentRepository.save(dept);
    }

    @Override
    public Doctor addDoctor(String fullName, String departmentId, String specialization,
                            String phone, String email, double consultationFee,
                            int slotDurationMinutes, Map<DayOfWeek, WorkingHours> schedule) {
        String cleanName = ValidationUtil.requireNonBlank(fullName, "Doctor name");
        Department dept = getDepartmentByIdOrThrow(departmentId);
        if (!dept.isActive()) {
            throw new ValidationException("Cannot assign doctor to inactive department: " + dept.getName());
        }
        String cleanSpec = ValidationUtil.requireNonBlank(specialization, "Specialization");
        String cleanPhone = ValidationUtil.requireValidPhone(phone);
        String cleanEmail = ValidationUtil.validateOptionalEmail(email);
        ValidationUtil.requirePositive(consultationFee, "Consultation fee");
        validateSlotDuration(slotDurationMinutes);
        validateSchedule(schedule);

        List<String> ids = doctorRepository.findAll().stream()
                .map(Doctor::getId)
                .collect(Collectors.toList());
        String id = IdGenerator.nextId("DOC", ids);

        Doctor doctor = new Doctor(id, cleanName, departmentId, cleanSpec, cleanPhone, cleanEmail,
                consultationFee, slotDurationMinutes, schedule, true);
        Doctor saved = doctorRepository.save(doctor);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.DOCTOR_UPDATED,
                "Doctors",
                "Added doctor " + saved.getFullName() + " (" + saved.getSpecialization() + ")",
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    @Override
    public Doctor updateDoctor(String doctorId, String fullName, String departmentId, String specialization,
                               String phone, String email, double consultationFee,
                               int slotDurationMinutes, Map<DayOfWeek, WorkingHours> schedule) {
        Doctor existing = getDoctorByIdOrThrow(doctorId);
        String cleanName = ValidationUtil.requireNonBlank(fullName, "Doctor name");
        getDepartmentByIdOrThrow(departmentId);
        String cleanSpec = ValidationUtil.requireNonBlank(specialization, "Specialization");
        String cleanPhone = ValidationUtil.requireValidPhone(phone);
        String cleanEmail = ValidationUtil.validateOptionalEmail(email);
        ValidationUtil.requirePositive(consultationFee, "Consultation fee");
        validateSlotDuration(slotDurationMinutes);
        validateSchedule(schedule);

        existing.setFullName(cleanName);
        existing.setDepartmentId(departmentId);
        existing.setSpecialization(cleanSpec);
        existing.setPhone(cleanPhone);
        existing.setEmail(cleanEmail);
        existing.setConsultationFee(consultationFee);
        existing.setSlotDurationMinutes(slotDurationMinutes);
        existing.setWorkingSchedule(schedule);

        Doctor saved = doctorRepository.save(existing);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.DOCTOR_UPDATED,
                "Doctors",
                "Updated profile/schedule for " + saved.getFullName(),
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    @Override
    public Doctor setDoctorActive(String doctorId, boolean active) {
        Doctor doctor = getDoctorByIdOrThrow(doctorId);
        doctor.setActive(active);
        Doctor saved = doctorRepository.save(doctor);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.DOCTOR_UPDATED,
                "Doctors",
                (active ? "Activated " : "Deactivated ") + saved.getFullName(),
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    @Override
    public Optional<Doctor> findDoctorById(String doctorId) {
        if (doctorId == null || doctorId.isBlank()) {
            return Optional.empty();
        }
        return doctorRepository.findById(doctorId.trim());
    }

    @Override
    public Doctor getDoctorByIdOrThrow(String doctorId) {
        return findDoctorById(doctorId)
                .orElseThrow(() -> new ValidationException("Doctor not found with ID: " + doctorId));
    }

    @Override
    public List<Doctor> findAllDoctors() {
        return doctorRepository.findAll();
    }

    @Override
    public List<Doctor> findActiveDoctors() {
        return doctorRepository.findBy(Doctor::isActive);
    }

    @Override
    public List<Doctor> findDoctorsByDepartment(String departmentId) {
        return doctorRepository.findBy(d -> departmentId != null && departmentId.equals(d.getDepartmentId()));
    }

    @Override
    public Optional<Department> findDepartmentById(String departmentId) {
        if (departmentId == null || departmentId.isBlank()) {
            return Optional.empty();
        }
        return departmentRepository.findById(departmentId.trim());
    }

    @Override
    public Department getDepartmentByIdOrThrow(String departmentId) {
        return findDepartmentById(departmentId)
                .orElseThrow(() -> new ValidationException("Department not found with ID: " + departmentId));
    }

    @Override
    public List<Department> findAllDepartments() {
        return departmentRepository.findAll();
    }

    private void validateSlotDuration(int minutes) {
        if (minutes < 10 || minutes > 120) {
            throw new ValidationException("Slot duration must be between 10 and 120 minutes.");
        }
    }

    private void validateSchedule(Map<DayOfWeek, WorkingHours> schedule) {
        if (schedule == null || schedule.isEmpty()) {
            throw new ValidationException("Doctor must have at least one working day configured.");
        }
        for (Map.Entry<DayOfWeek, WorkingHours> entry : schedule.entrySet()) {
            WorkingHours wh = entry.getValue();
            if (wh == null || wh.getStartTime() == null || wh.getEndTime() == null
                    || !wh.getStartTime().isBefore(wh.getEndTime())) {
                throw new ValidationException("Invalid working hours for " + entry.getKey()
                        + ": start time must be before end time.");
            }
        }
    }
}
