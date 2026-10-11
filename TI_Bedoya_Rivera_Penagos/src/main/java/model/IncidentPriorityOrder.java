package model;

import java.io.Serializable;
import java.util.Comparator;

/**
 * Ordering used by the shared structures (BinarySearchTree and PriorityQueue), whose convention is
 * "compare(a, b) &gt; 0 means a has MORE priority". It is the inverse of {@link IncidentComparator}
 * (whose negative result means "first has more priority", as the test design document states).
 * Ties are broken by the incident ID (the one registered first wins) so two different incidents never
 * compare as equal inside the tree. It is a named class (not a lambda) so the structures that hold it stay serializable (RF-16).
 */
public class IncidentPriorityOrder implements Comparator<Incident>, Serializable {

    private static final long serialVersionUID = 1L;

    private final IncidentComparator priority = new IncidentComparator();

    /** Time O(1), space O(1). */
    @Override
    public int compare(Incident first, Incident second) {
        int byPriority = priority.compare(second, first); // inverted on purpose
        if (byPriority != 0) {
            return byPriority;
        }
        return compareIds(second.getId(), first.getId()); // smaller (older) ID = more priority
    }

    /** Orders "INC-9" before "INC-10": shorter IDs first, then alphabetical. */
    private int compareIds(String first, String second) {
        if (first.length() != second.length()) {
            return Integer.compare(first.length(), second.length());
        }
        return first.compareTo(second);
    }
}
