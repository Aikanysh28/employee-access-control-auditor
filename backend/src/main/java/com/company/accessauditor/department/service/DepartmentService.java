package com.company.accessauditor.department.service;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.exception.BusinessRuleException;
import com.company.accessauditor.common.exception.ConflictException;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.department.dto.DepartmentRequest;
import com.company.accessauditor.department.dto.DepartmentResponse;
import com.company.accessauditor.department.entity.Department;
import com.company.accessauditor.department.mapper.DepartmentMapper;
import com.company.accessauditor.department.repository.DepartmentRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentService {

    static final String RESOURCE_NAME = "Department";
    private static final String DUPLICATE_NAME_MESSAGE = "A department with this name already exists";

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;
    private final AuditLogService auditLogService;

    public DepartmentService(DepartmentRepository departmentRepository,
                             DepartmentMapper departmentMapper,
                             AuditLogService auditLogService) {
        this.departmentRepository = departmentRepository;
        this.departmentMapper = departmentMapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        String name = request.name().trim();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException(DUPLICATE_NAME_MESSAGE);
        }
        Department department = departmentRepository.save(new Department(name, request.description()));
        DepartmentResponse response = departmentMapper.toResponse(department);
        auditLogService.record(AuditAction.DEPARTMENT_CREATED, AuditTargetType.DEPARTMENT,
                department.getId(), null, response);
        return response;
    }

    @Transactional
    public DepartmentResponse update(UUID id, DepartmentRequest request) {
        Department department = getEntity(id);
        String name = request.name().trim();
        if (departmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException(DUPLICATE_NAME_MESSAGE);
        }
        DepartmentResponse before = departmentMapper.toResponse(department);
        department.update(name, request.description());
        DepartmentResponse after = departmentMapper.toResponse(departmentRepository.saveAndFlush(department));
        auditLogService.record(AuditAction.DEPARTMENT_UPDATED, AuditTargetType.DEPARTMENT, id, before, after);
        return after;
    }

    @Transactional
    public DepartmentResponse changeStatus(UUID id, EntityStatus newStatus) {
        Department department = getEntity(id);
        if (newStatus == EntityStatus.INACTIVE && departmentRepository.hasActiveEmployees(id)) {
            throw new BusinessRuleException("A department with active employees cannot be deactivated");
        }
        DepartmentResponse before = departmentMapper.toResponse(department);
        department.changeStatus(newStatus);
        DepartmentResponse after = departmentMapper.toResponse(departmentRepository.saveAndFlush(department));
        auditLogService.record(AuditAction.DEPARTMENT_STATUS_CHANGED, AuditTargetType.DEPARTMENT, id, before, after);
        return after;
    }

    @Transactional(readOnly = true)
    public DepartmentResponse get(UUID id) {
        return departmentMapper.toResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<DepartmentResponse> list(EntityStatus status, Pageable pageable) {
        Page<Department> page = status == null
                ? departmentRepository.findAll(pageable)
                : departmentRepository.findByStatus(status, pageable);
        return page.map(departmentMapper::toResponse);
    }

    /**
     * Returns an active department for assigning employees to it.
     */
    @Transactional(readOnly = true)
    public Department getActiveEntity(UUID id) {
        Department department = getEntity(id);
        if (!department.isActive()) {
            throw new BusinessRuleException("Department is inactive");
        }
        return department;
    }

    @Transactional(readOnly = true)
    public void requireExists(UUID id) {
        if (!departmentRepository.existsById(id)) {
            throw new ResourceNotFoundException(RESOURCE_NAME, id);
        }
    }

    private Department getEntity(UUID id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME, id));
    }
}
