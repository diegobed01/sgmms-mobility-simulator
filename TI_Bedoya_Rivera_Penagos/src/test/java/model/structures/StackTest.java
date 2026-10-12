package model.structures;

import exceptions.EmptyStructureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StackTest {

    private Stack<Integer> stack;

    @BeforeEach
    void setUp() {
        stack = new Stack<>();
    }

    @Test
    void pushThenPeekReturnsLastPushed() {
        stack.push(1);
        stack.push(2);
        assertEquals(2, stack.peek());
        assertEquals(2, stack.size());
    }

    @Test
    void popFollowsLifoOrder() {
        stack.push(1);
        stack.push(2);
        stack.push(3);
        assertEquals(3, stack.pop());
        assertEquals(2, stack.pop());
        assertEquals(1, stack.pop());
        assertTrue(stack.isEmpty());
    }

    @Test
    void peekDoesNotRemove() {
        stack.push(7);
        stack.peek();
        assertEquals(1, stack.size());
    }

    @Test
    void popOnEmptyThrows() {
        assertThrows(EmptyStructureException.class, () -> stack.pop());
    }

    @Test
    void peekOnEmptyThrows() {
        assertThrows(EmptyStructureException.class, () -> stack.peek());
    }

    @Test
    void manyElements() {
        for (int i = 0; i < 1000; i++) {
            stack.push(i);
        }
        assertEquals(1000, stack.size());
        assertEquals(999, stack.pop());
    }
}
