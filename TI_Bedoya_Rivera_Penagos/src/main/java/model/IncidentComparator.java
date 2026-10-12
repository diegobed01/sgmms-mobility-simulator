package model;

import java.io.Serializable;
import java.util.Comparator;

/**
 * Priority criterion of the incidents (RF-5), as defined in the unit test design:
 * <b>a negative result means the first incident has MORE priority</b>.
 * <ol>
 *   <li>Higher severity first (HIGH &gt; MEDIUM &gt; LOW).</li>
 *   <li>Same severity: smaller generationTime first (the oldest one).</li>
 *   <li>Same severity and generationTime: returns 0.</li>
 * </ol>
 * generatedAt (LocalDateTime) never takes part in the comparison (N2).
 * The structures (BST and heap) use {@link IncidentPriorityOrder}, which inverts this result
 * and breaks the remaining ties by ID.
 * <p>Time O(1), space O(1).</p>
 */
public class IncidentComparator implements Comparator<Incident>, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public int compare(Incident a, Incident b) {
        int bySeverity = Integer.compare(b.getSeverity().getRank(), a.getSeverity().getRank());
        if (bySeverity != 0) {
            return bySeverity;
        }
        return Integer.compare(a.getGenerationTime(), b.getGenerationTime());
    }
}
