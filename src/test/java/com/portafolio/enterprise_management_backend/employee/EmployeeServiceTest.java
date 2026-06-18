package com.portafolio.enterprise_management_backend.employee;

import com.portafolio.enterprise_management_backend.department.model.Department;
import com.portafolio.enterprise_management_backend.department.repository.DepartmentRepository;
import com.portafolio.enterprise_management_backend.employee.dto.EmployeeRequest;
import com.portafolio.enterprise_management_backend.employee.dto.EmployeeResponse;
import com.portafolio.enterprise_management_backend.employee.model.Employee;
import com.portafolio.enterprise_management_backend.employee.repository.EmployeeRepository;
import com.portafolio.enterprise_management_backend.employee.service.EmployeeService;
import com.portafolio.enterprise_management_backend.exception.DepartmentNotFoundException;
import com.portafolio.enterprise_management_backend.exception.EmployeeNotFoundException;
import com.portafolio.enterprise_management_backend.user.model.User;
import com.portafolio.enterprise_management_backend.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private EmployeeService employeeService;


    private Department buildDepartment(Long id, String name) {
        Department dept = new Department();
        dept.setId(id);
        dept.setName(name);
        dept.setIsActive(true);
        return dept;
    }

    private Employee buildEmployee(Long id, Department dept) {
        Employee emp = new Employee();
        emp.setId(id);
        emp.setName("Ana Vargas");
        emp.setPosition("Backend Developer");
        emp.setDepartment(dept);
        emp.setIsActive(true);
        return emp;
    }

    private User buildUser(Long id, Long employeeId) {
        User user = new User();
        user.setId(id);
        user.setEmployeeId(employeeId);
        user.setEmail("ana.vargas@empresa.com");
        user.setPassword("hashed");
        user.setIsActive(true);
        return user;
    }


    @Nested
    @DisplayName("getEmployeeById")
    class GetEmployeeById {

        @Test
        @DisplayName("returns EmployeeResponse when employee exists")
        void returnsResponse_whenFound() {
            Department dept = buildDepartment(1L, "Engineering");
            Employee emp = buildEmployee(1L, dept);
            when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));

            EmployeeResponse result = employeeService.getEmployeeById(1L);

            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getName()).isEqualTo("Ana Vargas");
            assertThat(result.getDeptId()).isEqualTo(1L);
            assertThat(result.getDeptName()).isEqualTo("Engineering");
        }

        @Test
        @DisplayName("throws EmployeeNotFoundException when employee does not exist")
        void throwsEmployeeNotFoundException_whenNotFound() {
            when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> employeeService.getEmployeeById(99L))
                    .isInstanceOf(EmployeeNotFoundException.class)
                    .hasMessageContaining("99");
        }
    }


    @Nested
    @DisplayName("getAllEmployees")
    class GetAllEmployees {

        @Test
        @DisplayName("returns only active employees")
        void returnsActiveEmployees() {
            Department dept = buildDepartment(1L, "Engineering");
            when(employeeRepository.findByIsActiveTrue())
                    .thenReturn(List.of(buildEmployee(1L, dept), buildEmployee(2L, dept)));

            List<EmployeeResponse> result = employeeService.getAllEmployees();

            assertThat(result).hasSize(2);
        }

        @Test
        @DisplayName("returns empty list when no active employees exist")
        void returnsEmptyList_whenNoneActive() {
            when(employeeRepository.findByIsActiveTrue()).thenReturn(List.of());

            List<EmployeeResponse> result = employeeService.getAllEmployees();

            assertThat(result).isEmpty();
        }
    }


    @Nested
    @DisplayName("createEmployee")
    class CreateEmployee {

        @Test
        @DisplayName("persists employee with is_active = true")
        void persistsWithIsActiveTrue() {
            Department dept = buildDepartment(1L, "Engineering");
            EmployeeRequest request = new EmployeeRequest("Ana Vargas", "Backend Developer", 1L);

            when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
            when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> {
                Employee e = inv.getArgument(0);
                e.setId(10L);
                return e;
            });

            EmployeeResponse result = employeeService.createEmployee(request);

            assertThat(result.getIsActive()).isTrue();
            assertThat(result.getName()).isEqualTo("Ana Vargas");
            assertThat(result.getDeptId()).isEqualTo(1L);
            verify(employeeRepository).save(argThat(e -> Boolean.TRUE.equals(e.getIsActive())));
        }

        @Test
        @DisplayName("throws DepartmentNotFoundException when department does not exist")
        void throwsDepartmentNotFoundException_whenDeptNotFound() {
            EmployeeRequest request = new EmployeeRequest("Ana Vargas", "Backend Developer", 99L);
            when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> employeeService.createEmployee(request))
                    .isInstanceOf(DepartmentNotFoundException.class)
                    .hasMessageContaining("99");

            verify(employeeRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("updateEmployee")
    class UpdateEmployee {

        @Test
        @DisplayName("updates name, position and department correctly")
        void updatesFieldsCorrectly() {
            Department oldDept = buildDepartment(1L, "Engineering");
            Department newDept = buildDepartment(2L, "Product");
            Employee emp = buildEmployee(1L, oldDept);
            EmployeeRequest request = new EmployeeRequest("Ana Vargas Updated", "Senior Developer", 2L);

            when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
            when(departmentRepository.findById(2L)).thenReturn(Optional.of(newDept));
            when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            EmployeeResponse result = employeeService.updateEmployee(1L, request);

            assertThat(result.getName()).isEqualTo("Ana Vargas Updated");
            assertThat(result.getPosition()).isEqualTo("Senior Developer");
            assertThat(result.getDeptId()).isEqualTo(2L);
            assertThat(result.getDeptName()).isEqualTo("Product");
        }

        @Test
        @DisplayName("throws EmployeeNotFoundException when employee does not exist")
        void throwsEmployeeNotFoundException_whenEmployeeNotFound() {
            when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> employeeService.updateEmployee(99L,
                    new EmployeeRequest("x", "y", 1L)))
                    .isInstanceOf(EmployeeNotFoundException.class)
                    .hasMessageContaining("99");
        }

        @Test
        @DisplayName("throws DepartmentNotFoundException when department does not exist")
        void throwsDepartmentNotFoundException_whenDeptNotFound() {
            Department dept = buildDepartment(1L, "Engineering");
            Employee emp = buildEmployee(1L, dept);

            when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
            when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> employeeService.updateEmployee(1L,
                    new EmployeeRequest("x", "y", 99L)))
                    .isInstanceOf(DepartmentNotFoundException.class)
                    .hasMessageContaining("99");

            verify(employeeRepository, never()).save(any());
        }
    }


    @Nested
    @DisplayName("deactivateEmployee")
    class DeactivateEmployee {

        @Test
        @DisplayName("sets is_active = false on the employee")
        void setsIsActiveFalse() {
            Department dept = buildDepartment(1L, "Engineering");
            Employee emp = buildEmployee(1L, dept);

            when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
            when(userRepository.findByEmployeeId(1L)).thenReturn(Optional.empty());
            when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            employeeService.deactivateEmployee(1L);

            verify(employeeRepository).save(argThat(e -> Boolean.FALSE.equals(e.getIsActive())));
        }

        @Test
        @DisplayName("throws EmployeeNotFoundException when employee does not exist")
        void throwsEmployeeNotFoundException_whenNotFound() {
            when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> employeeService.deactivateEmployee(99L))
                    .isInstanceOf(EmployeeNotFoundException.class)
                    .hasMessageContaining("99");

            verify(employeeRepository, never()).save(any());
        }

        @Test
        @DisplayName("also deactivates user account when one exists")
        void cascadesDeactivationToUserAccount() {
            Department dept = buildDepartment(1L, "Engineering");
            Employee emp = buildEmployee(1L, dept);
            User user = buildUser(1L, 1L);

            when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
            when(userRepository.findByEmployeeId(1L)).thenReturn(Optional.of(user));
            when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            employeeService.deactivateEmployee(1L);

            verify(userRepository).save(argThat(u -> Boolean.FALSE.equals(u.getIsActive())));
        }

        @Test
        @DisplayName("skips user deactivation when employee has no user account")
        void skipsUserDeactivation_whenNoUserAccount() {
            Department dept = buildDepartment(1L, "Engineering");
            Employee emp = buildEmployee(1L, dept);

            when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
            when(userRepository.findByEmployeeId(1L)).thenReturn(Optional.empty());
            when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            employeeService.deactivateEmployee(1L);

            verify(userRepository, never()).save(any());
        }
    }


    @Nested
    @DisplayName("activateEmployee")
    class ActivateEmployee {

        @Test
        @DisplayName("sets is_active = true on an inactive employee")
        void setsIsActiveTrue() {
            Department dept = buildDepartment(1L, "Engineering");
            Employee emp = buildEmployee(1L, dept);
            emp.setIsActive(false);

            when(employeeRepository.findByIdIgnoringActive(1L)).thenReturn(Optional.of(emp));
            when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            EmployeeResponse result = employeeService.activateEmployee(1L);

            assertThat(result.getIsActive()).isTrue();
            verify(employeeRepository).save(argThat(e -> Boolean.TRUE.equals(e.getIsActive())));
        }

        @Test
        @DisplayName("throws EmployeeNotFoundException when employee does not exist")
        void throwsEmployeeNotFoundException_whenNotFound() {
            when(employeeRepository.findByIdIgnoringActive(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> employeeService.activateEmployee(99L))
                    .isInstanceOf(EmployeeNotFoundException.class)
                    .hasMessageContaining("99");

            verify(employeeRepository, never()).save(any());
        }
    }
}
