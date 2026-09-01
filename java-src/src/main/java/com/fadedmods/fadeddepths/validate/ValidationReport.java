package com.fadedmods.fadeddepths.validate;

import java.util.ArrayList;
import java.util.List;

public final class ValidationReport {
    public final List<String> errors = new ArrayList<>();
    public final List<String> warnings = new ArrayList<>();

    public void error(String message) {
        errors.add(message);
    }

    public void warn(String message) {
        warnings.add(message);
    }

    public boolean ok() {
        return errors.isEmpty();
    }

    public String summary() {
        if (ok()) {
            return "ok warnings=" + warnings.size();
        }
        return String.join("; ", errors);
    }
}
