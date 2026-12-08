package com.company.accessauditor.employee.mapper;

import com.company.accessauditor.employee.dto.EmployeeRequest;
import com.company.accessauditor.employee.dto.EmployeeResponse;
import com.company.accessauditor.employee.entity.Employee;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface EmployeeMapper {

    @Mapping(target = "departmentId", source = "department.id")
    @Mapping(target = "departmentName", source = "department.name")
    EmployeeResponse toResponse(Employee employee);

    Employee.EmployeeDetails toDetails(EmployeeRequest request);
}
