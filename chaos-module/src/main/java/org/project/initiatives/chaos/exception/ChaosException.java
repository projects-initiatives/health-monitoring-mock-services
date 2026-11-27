package org.project.initiatives.chaos.exception;

import org.project.initiatives.chaos.model.Fault;
import org.project.initiatives.chaos.health.ChaosGuard;

/** Thrown by {@link ChaosGuard} when a dependency is "switched off" by a fault. */
public class ChaosException extends RuntimeException {
    private final Fault fault;

    public ChaosException(Fault fault, String message) {
        super(message);
        this.fault = fault;
    }

    public Fault getFault() {
        return fault;
    }
}
