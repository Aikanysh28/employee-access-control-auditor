package com.company.accessauditor.employee.service;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.exception.ConflictException;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.department.entity.Department;
import com.company.accessauditor.department.service.DepartmentService;
import com.company.accessauditor.employee.dto.EmployeeFilter;
import com.company.accessauditor.employee.dto.EmployeeRequest;
import com.company.accessauditor.employee.dto.EmployeeResponse;
import com.company.accessauditor.employee.entity.Employee;
import com.company.accessauditor.employee.mapper.EmployeeMapper;
import com.company.accessauditor.employee.repository.EmployeeRepository;
import com.company.accessauditor.employee.repository.EmployeeSpecifications;
import com.company.accessauditor.user.service.UserService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeService {

    public static final String RESOURCE_NAME = "Employee";
    /** Cursor of {@link #findBatchAfter(UUID, int)} that starts from the first employee. */
    public static final UUID FIRST_BATCH = new UUID(0L, 0L);

    private final EmployeeRepository employeeRepository;
    private final DepartmentService departmentService;
    private final UserService userService;
    private final EmployeeMapper employeeMapper;
    private final AuditLogService auditLogService;

    public EmployeeService(EmployeeRepository employeeRepository,
                           DepartmentService departmentService,
                           UserService userService,
                           EmployeeMapper employeeMapper,
                           AuditLogService auditLogService) {
        this.employeeRepository = employeeRepository;
        this.departmentService = departmentService;
        this.userService = userService;
        this.employeeMapper = employeeMapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        EmployeeRequest normalized = normalize(request);
        if (employeeRepository.existsByEmailIgnoreCase(normalized.email())) {
            throw new ConflictException("An employee with this email already exists");
        }
        if (employeeRepository.existsByEmployeeNumber(normalized.employeeNumber())) {
            throw new ConflictException("An employee with this employee number already exists");
        }
        Department department = departmentService.getActiveEntity(normalized.departmentId());
        Employee employee = employeeRepository.save(new Employee(employeeMapper.toDetails(normalized), department));
        EmployeeResponse response = employeeMapper.toResponse(employee);
        auditLogService.record(AuditAction.EMPLOYEE_CREATED, AuditTargetType.EMPLOYEE, employee.getId(), null, response);
        return response;
    }

    @Transactional
    public EmployeeResponse update(UUID id, EmployeeRequest request) {
        EmployeeRequest normalized = normalize(request);
        Employee employee = getEntity(id);
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(normalized.email(), id)) {
            throw new ConflictException("An employee with this email already exists");
        }
        if (employeeRepository.existsByEmployeeNumberAndIdNot(normalized.employeeNumber(), id)) {
            throw new ConflictException("An employee with this employee number already exists");
        }
        Department department = employee.getDepartment().getId().equals(normalized.departmentId())
                ? employee.getDepartment()
                : departmentService.getActiveEntity(normalized.departmentId());
        EmployeeResponse before = employeeMapper.toResponse(employee);
        employee.update(employeeMapper.toDetails(normalized), department);
        return saveAndLog(employee, AuditAction.EMPLOYEE_UPDATED, before);
    }

    @Transactional
    public EmployeeResponse changeStatus(UUID id, EntityStatus newStatus) {
        Employee employee = getEntity(id);
        EmployeeResponse before = employeeMapper.toResponse(employee);
        employee.changeStatus(newStatus);
        AuditAction action = newStatus == EntityStatus.ACTIVE
                ? AuditAction.EMPLOYEE_ACTIVATED
                : AuditAction.EMPLOYEE_DEACTIVATED;
        return saveAndLog(employee, action, before);
    }

    /**
     * Records the last login to corporate systems, reported by an administrator or an import.
     */
    @Transactional
    public EmployeeResponse updateLastLogin(UUID id, Instant lastLoginAt) {
        Employee employee = getEntity(id);
        EmployeeResponse before = employeeMapper.toResponse(employee);
        employee.recordCorporateLogin(lastLoginAt);
        return saveAndLog(employee, AuditAction.EMPLOYEE_LAST_LOGIN_UPDATED, before);
    }

    @Transactional
    public EmployeeResponse linkUser(UUID id, UUID userId) {
        Employee employee = getEntity(id);
        userService.requireExists(userId);
        if (employee.getUserId() != null) {
            throw new ConflictException("The employee is already linked to an application user");
        }
        if (employeeRepository.existsByUserId(userId)) {
            throw new ConflictException("The application user is already linked to another employee");
        }
        EmployeeResponse before = employeeMapper.toResponse(employee);
        employee.linkUser(userId);
        return saveAndLog(employee, AuditAction.EMPLOYEE_USER_LINKED, before);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(UUID id) {
        return employeeMapper.toResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<EmployeeResponse> search(EmployeeFilter filter, Pageable pageable) {
        if (filter.departmentId() != null) {
            departmentService.requireExists(filter.departmentId());
        }
        return employeeRepository.findAll(EmployeeSpecifications.matching(filter), pageable)
                .map(employeeMapper::toResponse);
    }

    /**
     * Status of the employee linked to an application user, used to block access of deactivated
     * employees. Empty when the user is not linked to an employee.
     */
    @Transactional(readOnly = true)
    public Optional<EntityStatus> findLinkedEmployeeStatus(UUID userId) {
        return employeeRepository.findStatusByUserId(userId);
    }

    @Transactional(readOnly = true)
    public Employee getEntity(UUID id) {
        return employeeRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME, id));
    }

    /**
     * The next batch of employees of any status with their departments, in id order.
     *
     * @param afterId the last id of the previous batch, or {@link #FIRST_BATCH} to start
     */
    @Transactional(readOnly = true)
    public List<Employee> findBatchAfter(UUID afterId, int batchSize) {
        return employeeRepository.findByIdGreaterThanOrderByIdAsc(afterId, Limit.of(batchSize));
    }

    /**
     * A reference for associations, without loading the employee. The id must exist.
     */
    public Employee getReference(UUID id) {
        return employeeRepository.getReferenceById(id);
    }

    @Transactional(readOnly = true)
    public void requireExists(UUID id) {
        if (!employeeRepository.existsById(id)) {
            throw new ResourceNotFoundException(RESOURCE_NAME, id);
        }
    }

    private EmployeeResponse saveAndLog(Employee employee, AuditAction action, EmployeeResponse before) {
        EmployeeResponse after = employeeMapper.toResponse(employeeRepository.saveAndFlush(employee));
        auditLogService.record(action, AuditTargetType.EMPLOYEE, employee.getId(), before, after);
        return after;
    }

    private static EmployeeRequest normalize(EmployeeRequest request) {
        return new EmployeeRequest(
                request.employeeNumber().trim(),
                request.firstName().trim(),
                request.lastName().trim(),
                request.email().trim(),
                request.departmentId(),
                request.jobTitle().trim(),
                request.hiredAt());
    }
}
