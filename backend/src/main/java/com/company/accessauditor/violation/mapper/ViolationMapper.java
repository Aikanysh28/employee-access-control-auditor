package com.company.accessauditor.violation.mapper;

import com.company.accessauditor.violation.dto.ViolationCommentResponse;
import com.company.accessauditor.violation.dto.ViolationResponse;
import com.company.accessauditor.violation.dto.ViolationStatusChangeResponse;
import com.company.accessauditor.violation.entity.Violation;
import com.company.accessauditor.violation.entity.ViolationComment;
import com.company.accessauditor.violation.entity.ViolationStatusChange;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ViolationMapper {

    @Mapping(target = "employeeId", source = "employee.id")
    @Mapping(target = "employeeNumber", source = "employee.employeeNumber")
    @Mapping(target = "employeeName",
            expression = "java(violation.getEmployee().getFirstName() + \" \" + violation.getEmployee().getLastName())")
    ViolationResponse toResponse(Violation violation);

    ViolationCommentResponse toResponse(ViolationComment comment);

    ViolationStatusChangeResponse toResponse(ViolationStatusChange change);
}
