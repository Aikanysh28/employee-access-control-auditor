package com.company.accessauditor.policy.entity;

/**
 * What an access policy applies to. Job title policies are used by the excessive privileges rule,
 * department policies by the unauthorized department access rule.
 */
public enum PolicyType {
    JOB_TITLE,
    DEPARTMENT
}
