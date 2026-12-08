package com.company.accessauditor.department.mapper;

import com.company.accessauditor.department.dto.DepartmentResponse;
import com.company.accessauditor.department.entity.Department;
import org.mapstruct.Mapper;

@Mapper
public interface DepartmentMapper {

    DepartmentResponse toResponse(Department department);
}
