package model;

import java.io.Serializable;
import java.util.Comparator;

/**
 * Higher severity first; if tied, the oldest incident first.
 * Never returns 0 for different incidents so the BST can store both.
 */
public class IncidentComparator implements Comparator<Incident>, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public int compare(Incident a, Incident b) {
        int bySeverity = Integer.compare(a.getSeverity().getRank(), b.getSeverity().getRank());
        if (bySeverity != 0) {
            return bySeverity;
        }
        int byTime = b.getGeneratedAt().compareTo(a.getGeneratedAt());
        if (byTime != 0) {
            return byTime;
        }
        return a.getId().compareTo(b.getId());
    }
}
