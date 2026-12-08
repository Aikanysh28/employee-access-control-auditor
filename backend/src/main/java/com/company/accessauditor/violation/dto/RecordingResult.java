package com.company.accessauditor.violation.dto;

/**
 * What happened to the detections of one batch.
 *
 * @param created    new violations
 * @param redetected active violations detected again
 * @param suppressed detections of issues marked as false positives
 */
public record RecordingResult(int created, int redetected, int suppressed) {

    public static final RecordingResult EMPTY = new RecordingResult(0, 0, 0);

    /**
     * Detections that count as violations of the run: suppressed false positives are excluded.
     */
    public int reported() {
        return created + redetected;
    }

    public RecordingResult plus(RecordingResult other) {
        return new RecordingResult(
                created + other.created, redetected + other.redetected, suppressed + other.suppressed);
    }
}
