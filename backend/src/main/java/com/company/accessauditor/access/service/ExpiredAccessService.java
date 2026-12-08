package com.company.accessauditor.access.service;

import com.company.accessauditor.access.dto.ExpiredAssignment;
import com.company.accessauditor.access.repository.ExpiredAssignmentQuery;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reports assignments that expired but are still marked ACTIVE. Such assignments no longer grant
 * permissions (see {@link EffectivePermissionsService}); the audit reports them so that their
 * records get cleaned up. Reading them never changes their status.
 */
@Service
public class ExpiredAccessService {

    private final ExpiredAssignmentQuery expiredAssignmentQuery;

    public ExpiredAccessService(ExpiredAssignmentQuery expiredAssignmentQuery) {
        this.expiredAssignmentQuery = expiredAssignmentQuery;
    }

    /**
     * @return expired assignments by employee id; employees without any are absent from the map
     */
    @Transactional(readOnly = true)
    public Map<UUID, List<ExpiredAssignment>> findExpiredButActive(Collection<UUID> employeeIds, Instant moment) {
        return expiredAssignmentQuery.find(employeeIds, moment).stream()
                .collect(Collectors.groupingBy(ExpiredAssignment::employeeId));
    }
}
