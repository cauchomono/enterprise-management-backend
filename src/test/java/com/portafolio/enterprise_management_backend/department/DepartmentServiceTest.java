package com.portafolio.enterprise_management_backend.department;

import com.portafolio.enterprise_management_backend.department.dto.DepartmentRequest;
import com.portafolio.enterprise_management_backend.department.dto.DepartmentResponse;
import com.portafolio.enterprise_management_backend.department.model.Department;
import com.portafolio.enterprise_management_backend.department.repository.DepartmentRepository;
import com.portafolio.enterprise_management_backend.department.service.DepartmentService;
import com.portafolio.enterprise_management_backend.employee.repository.EmployeeRepository;
import com.portafolio.enterprise_management_backend.exception.DepartmentHasActiveEmployeesException;
import com.portafolio.enterprise_management_backend.exception.DepartmentNotFoundException;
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
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private DepartmentService departmentService;


    private Department buildDepartment(Long id, String name) {
        Department dept = new Department();
        dept.setId(id);
        dept.setName(name);
        dept.setDescription("Test description");
        dept.setIsActive(true);
        return dept;
    }


    @Nested
    @DisplayName("getAllDepartments")
    class GetAllDepartments {

        @Test
        @DisplayName("returns only active departments")
        void returnsActiveDepartments() {
            when(departmentRepository.findByIsActiveTrue())
                    .thenReturn(List.of(buildDepartment(1L, "Engineering"), buildDepartment(2L, "Product")));

            List<DepartmentResponse> result = departmentService.getAllDepartments();

            assertThat(result).hasSize(2);
            assertThat(result).extracting(DepartmentResponse::getName)
                    .containsExactly("Engineering", "Product");
        }

        @Test
        @DisplayName("returns empty list when no active departments exist")
        void returnsEmptyList_whenNoneActive() {
            when(departmentRepository.findByIsActiveTrue()).thenReturn(List.of());

            List<DepartmentResponse> result = departmentService.getAllDepartments();

            assertThat(result).isEmpty();
        }
    }


    @Nested
    @DisplayName("createDepartment")
    class CreateDepartment {

        @Test
        @DisplayName("persists department with is_active = true")
        void persistsWithIsActiveTrue() {
            DepartmentRequest request = new DepartmentRequest("Engineering", "Core development");

            when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> {
                Department d = inv.getArgument(0);
                d.setId(1L);
                return d;
            });

            DepartmentResponse result = departmentService.createDepartment(request);

            assertThat(result.getIsActive()).isTrue();
            assertThat(result.getName()).isEqualTo("Engineering");
            assertThat(result.getDescription()).isEqualTo("Core development");
            verify(departmentRepository).save(argThat(d -> Boolean.TRUE.equals(d.getIsActive())));
        }

        @Test
        @DisplayName("persists department with null description when not provided")
        void persistsWithNullDescription_whenNotProvided() {
            DepartmentRequest request = new DepartmentRequest("Engineering", null);

            when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> {
                Department d = inv.getArgument(0);
                d.setId(1L);
                return d;
            });

            DepartmentResponse result = departmentService.createDepartment(request);

            assertThat(result.getDescription()).isNull();
        }
    }


    @Nested
    @DisplayName("updateDepartment")
    class UpdateDepartment {

        @Test
        @DisplayName("updates name and description correctly")
        void updatesFieldsCorrectly() {
            Department dept = buildDepartment(1L, "Engineering");
            DepartmentRequest request = new DepartmentRequest("Engineering Updated", "New description");

            when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
            when(departmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            DepartmentResponse result = departmentService.updateDepartment(1L, request);

            assertThat(result.getName()).isEqualTo("Engineering Updated");
            assertThat(result.getDescription()).isEqualTo("New description");
        }

        @Test
        @DisplayName("throws DepartmentNotFoundException when department does not exist")
        void throwsDepartmentNotFoundException_whenNotFound() {
            when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> departmentService.updateDepartment(99L,
                    new DepartmentRequest("x", "y")))
                    .isInstanceOf(DepartmentNotFoundException.class)
                    .hasMessageContaining("99");

            verify(departmentRepository, never()).save(any());
        }
    }


    @Nested
    @DisplayName("deactivateDepartment")
    class DeactivateDepartment {

        @Test
        @DisplayName("sets is_active = false when no active employees exist")
        void setsIsActiveFalse_whenNoActiveEmployees() {
            Department dept = buildDepartment(1L, "Engineering");

            when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
            when(employeeRepository.existsByDepartmentIdAndIsActiveTrue(1L)).thenReturn(false);
            when(departmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            departmentService.deactivateDepartment(1L);

            verify(departmentRepository).save(argThat(d -> Boolean.FALSE.equals(d.getIsActive())));
        }

        @Test
        @DisplayName("throws DepartmentNotFoundException when department does not exist")
        void throwsDepartmentNotFoundException_whenNotFound() {
            when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> departmentService.deactivateDepartment(99L))
                    .isInstanceOf(DepartmentNotFoundException.class)
                    .hasMessageContaining("99");

            verify(departmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws DepartmentHasActiveEmployeesException when active employees exist")
        void throwsDepartmentHasActiveEmployeesException_whenActiveEmployeesExist() {
            Department dept = buildDepartment(1L, "Engineering");

            when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
            when(employeeRepository.existsByDepartmentIdAndIsActiveTrue(1L)).thenReturn(true);

            assertThatThrownBy(() -> departmentService.deactivateDepartment(1L))
                    .isInstanceOf(DepartmentHasActiveEmployeesException.class)
                    .hasMessageContaining("1");

            verify(departmentRepository, never()).save(any());
        }
    }


    @Nested
    @DisplayName("activateDepartment")
    class ActivateDepartment {

        @Test
        @DisplayName("sets is_active = true on an inactive department")
        void setsIsActiveTrue() {
            Department dept = buildDepartment(1L, "Engineering");
            dept.setIsActive(false);

            when(departmentRepository.findByIdIgnoringActive(1L)).thenReturn(Optional.of(dept));
            when(departmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            DepartmentResponse result = departmentService.activateDepartment(1L);

            assertThat(result.getIsActive()).isTrue();
            verify(departmentRepository).save(argThat(d -> Boolean.TRUE.equals(d.getIsActive())));
        }

        @Test
        @DisplayName("throws DepartmentNotFoundException when department does not exist")
        void throwsDepartmentNotFoundException_whenNotFound() {
            when(departmentRepository.findByIdIgnoringActive(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> departmentService.activateDepartment(99L))
                    .isInstanceOf(DepartmentNotFoundException.class)
                    .hasMessageContaining("99");

            verify(departmentRepository, never()).save(any());
        }
    }
}
