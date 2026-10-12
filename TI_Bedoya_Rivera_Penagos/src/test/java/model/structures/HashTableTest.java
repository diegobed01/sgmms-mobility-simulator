package model.structures;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HashTableTest {

    private HashTable<String, Integer> table;

    @BeforeEach
    void setUp() {
        table = new HashTable<>();
    }

    @Test
    void putAndGet() {
        table.put("PAT-01", 1);
        table.put("AMB-01", 2);
        assertEquals(1, table.get("PAT-01"));
        assertEquals(2, table.get("AMB-01"));
        assertEquals(2, table.size());
    }

    @Test
    void putExistingKeyReplacesValueWithoutGrowing() {
        table.put("PAT-01", 1);
        table.put("PAT-01", 99);
        assertEquals(99, table.get("PAT-01"));
        assertEquals(1, table.size());
    }

    @Test
    void getMissingKeyReturnsNull() {
        assertNull(table.get("NOPE"));
        assertFalse(table.containsKey("NOPE"));
    }

    @Test
    void removeReturnsValueAndDeletesKey() {
        table.put("A", 1);
        assertEquals(1, table.remove("A"));
        assertFalse(table.containsKey("A"));
        assertNull(table.remove("A"));
        assertTrue(table.isEmpty());
    }

    /** "Aa" and "BB" have the same hashCode (2112), so they always fall in the same bucket. */
    @Test
    void collisionsAreResolvedByChaining() {
        assertEquals("Aa".hashCode(), "BB".hashCode());
        assertEquals(table.indexFor("Aa"), table.indexFor("BB"));
        table.put("Aa", 1);
        table.put("BB", 2);
        assertEquals(1, table.get("Aa"));
        assertEquals(2, table.get("BB"));
        table.remove("Aa");
        assertNull(table.get("Aa"));
        assertEquals(2, table.get("BB"));
    }

    @Test
    void rehashKeepsLoadFactorAndAllKeys() {
        int initialCapacity = table.capacity();
        for (int i = 0; i < 100; i++) {
            table.put("V-" + i, i);
        }
        assertTrue(table.capacity() > initialCapacity);
        assertTrue(table.loadFactor() <= HashTable.MAX_LOAD_FACTOR);
        for (int i = 0; i < 100; i++) {
            assertEquals(i, table.get("V-" + i));
        }
    }

    @Test
    void nullKeyThrows() {
        assertThrows(NullPointerException.class, () -> table.put(null, 1));
    }
}
