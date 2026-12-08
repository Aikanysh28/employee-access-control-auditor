package com.company.accessauditor.common.validation;

/**
 * Naming convention for codes such as permission and business role names, for example {@code FINANCE_READ}.
 */
public final class CodeNaming {

    public static final String NAME_PATTERN = "^[A-Z][A-Z0-9_]*$";
    public static final String NAME_MESSAGE = "must contain only upper-case letters, digits and underscores";

    private CodeNaming() {
    }
}
