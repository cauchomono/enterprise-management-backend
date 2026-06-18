package com.portafolio.enterprise_management_backend.employee.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class EmployeeResponse {
    private Long id;
    private String name;
    private String position;
    private Boolean isActive;
    private Long deptId;
    private String deptName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
