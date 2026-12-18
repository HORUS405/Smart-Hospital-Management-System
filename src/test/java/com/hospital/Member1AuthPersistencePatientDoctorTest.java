package com.hospital;

import com.hospital.auth.Role;
import com.hospital.auth.User;
import com.hospital.auth.UserAccount;
import com.hospital.auth.UserFactory;
import com.hospital.core.ApplicationContext;
import com.hospital.doctor.Department;
import com.hospital.doctor.Doctor;
import com.hospital.doctor.WorkingHours;
import com.hospital.exception.DataPersistenceException;
import com.hospital.exception.UnauthorizedActionException;
import com.hospital.exception.ValidationException;
import com.hospital.patient.Patient;
import com.hospital.persistence.FileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Member 1 Unit Tests:
 * Factory Method, RBAC Protection Proxy, Patient validation & duplicate prevention,
 * Doctor/Department management, and Scenario 2 file persistence failure recovery.
 */
class Member1AuthPersistencePatientDoctorTest {

    @Test
    void factoryMethodCreatesRoleSpecificUserSubclasses() {
        User admin = UserFactory.buildUser(new UserAccount("U1", "a", "h", "Admin", Role.ADMIN, null, true));
        User rec = UserFactory.buildUser(new UserAccount("U2", "r", "h", "Rec", Role.RECEPTIONIST, null, true));
        User doc = UserFactory.buildUser(new UserAccount("U3", "d", "h", "Doc", Role.DOCTOR, "DOC-1001", true));
        User pharm = UserFactory.buildUser(new UserAccount("U4", "p", "h", "Pharm", Role.PHARMACIST, null, true));
        User acc = UserFactory.buildUser(new UserAccount("U5", "c", "h", "Acc", Role.ACCOUNTANT, null, true));

        assertInstanceOf(User.AdminUser.class, admin);
        assertInstanceOf(User.ReceptionistUser.class, rec);
        assertInstanceOf(User.DoctorUser.class, doc);
        assertInstanceOf(User.PharmacistUser.class, pharm);
        assertInstanceOf(User.AccountantUser.class, acc);
    }

    @Test
    void protectionProxyBlocksUnauthorizedRoles(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        // Pharmacist cannot register patients or deactivate doctors
        ctx.getAuthService().login("pharmacist", "pharm123");

        assertThrows(UnauthorizedActionException.class, () ->
                ctx.getPatientService().registerPatient("Blocked Patient", "29901010201111",
                        LocalDate.of(1999, 1, 1), "Male", "01099112233", "b@b.com",
                        "Alex", "O+", "None", "01000000000"));

        Doctor doc = ctx.getDoctorService().findAllDoctors().get(0);
        assertThrows(UnauthorizedActionException.class, () ->
                ctx.getDoctorService().setDoctorActive(doc.getId(), false));
    }

    @Test
    void patientValidationAndDuplicatePrevention(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("reception", "rec123");

        Patient created = ctx.getPatientService().registerPatient(
                "Hossam Hassan", "29505050205566", LocalDate.of(1995, 5, 5),
                "Male", "01077889900", "hossam@mail.com", "Sidi Gaber", "B+", "None", "01011112222");
        assertTrue(created.getId().startsWith("PAT-"));

        // Duplicate National ID
        assertThrows(ValidationException.class, () ->
                ctx.getPatientService().registerPatient(
                        "Other Person", "29505050205566", LocalDate.of(1992, 1, 1),
                        "Male", "01199998888", "", "", "A+", "None", ""));

        // Duplicate Phone
        assertThrows(ValidationException.class, () ->
                ctx.getPatientService().registerPatient(
                        "Other Person", "29505050209999", LocalDate.of(1992, 1, 1),
                        "Male", "01077889900", "", "", "A+", "None", ""));

        // Invalid future DOB
        assertThrows(ValidationException.class, () ->
                ctx.getPatientService().registerPatient(
                        "Future Baby", "29505050208888", LocalDate.now().plusDays(5),
                        "Female", "01288887777", "", "", "O+", "None", ""));

        // Multi-criteria search
        List<Patient> found = ctx.getPatientService().search("Hossam", "B+");
        assertEquals(1, found.size());
        assertEquals(created.getId(), found.get(0).getId());
    }

    @Test
    void doctorAndExtensibleDepartmentManagement(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("admin", "admin123");

        Department neuro = ctx.getDoctorService().createDepartment("Neurology", "Brain and nervous system");
        assertTrue(neuro.getId().startsWith("DEP-"));

        Map<DayOfWeek, WorkingHours> sched = new EnumMap<>(DayOfWeek.class);
        sched.put(DayOfWeek.MONDAY, new WorkingHours(LocalTime.of(9, 0), LocalTime.of(14, 0)));

        Doctor doc = ctx.getDoctorService().addDoctor(
                "Dr. Rami Nabil", neuro.getId(), "Neurologist",
                "01066554433", "rami@alexhospital.eg", 550.0, 30, sched);
        assertTrue(doc.isActive());

        Doctor deactivated = ctx.getDoctorService().setDoctorActive(doc.getId(), false);
        assertFalse(deactivated.isActive());
    }

    @Test
    void scenario2CorruptedFileRecoversFromBackupWithoutCrashing(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("patients.json");
        FileRepository<Patient, String> repo = new FileRepository<>(file, Patient.class, Patient::getId);

        Patient p1 = new Patient("PAT-1001", "Ali", "29901010201111", LocalDate.of(1999, 1, 1),
                "Male", "01011111111", "", "", "O+", "None", "", null);
        Patient p2 = new Patient("PAT-1002", "Sara", "29901010202222", LocalDate.of(1999, 2, 2),
                "Female", "01022222222", "", "", "A+", "None", "", null);
        repo.save(p1);
        repo.save(p2); // Creates .bak containing p1

        // Simulate disk corruption in primary JSON file
        Files.writeString(file, "{ CORRUPT JSON @@@", StandardCharsets.UTF_8);

        // Reloading should NOT crash; it should quarantine corrupt file and recover from .bak
        FileRepository<Patient, String> recovered = new FileRepository<>(file, Patient.class, Patient::getId);
        assertNotNull(recovered.getLastRecoveryWarning());
        assertTrue(recovered.existsById("PAT-1001"));
    }

    @Test
    void scenario2WriteFailureThrowsPersistenceExceptionAndRollsBackMemory(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("departments.json");
        FileRepository<Department, String> badRepo = new FileRepository<>(file, Department.class, Department::getId);

        // Replace target path with a non-empty directory after load so atomic move fails cleanly
        Files.createDirectories(file.resolve("blocking_child"));
        Department d = new Department("DEP-9999", "Test", "Desc", true);

        assertThrows(DataPersistenceException.class, () -> badRepo.save(d));
        assertFalse(badRepo.existsById("DEP-9999"), "In-memory store should roll back on write failure");
    }
}
