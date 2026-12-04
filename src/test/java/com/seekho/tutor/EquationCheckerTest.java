package com.seekho.tutor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EquationCheckerTest {

    @Test
    void catchesTheMissedDistribution() {
        assertFalse(EquationChecker.sameSolutions("3(x + 2) = 15", "3x + 2 = 15"));
    }

    @Test
    void acceptsTwoDifferentValidMethods() {
        assertTrue(EquationChecker.sameSolutions("3(x + 2) = 15", "3x + 6 = 15"));
        assertTrue(EquationChecker.sameSolutions("3(x + 2) = 15", "x + 2 = 5"));
    }

    @Test
    void comparesFractionalSolutionsExactly() {
        assertTrue(EquationChecker.sameSolutions("3x = 1", "6x = 2"));
        assertFalse(EquationChecker.sameSolutions("3x = 1", "3x = -1"));
    }

    @Test
    void distinguishesAllSolutionsFromNoSolution() {
        assertTrue(EquationChecker.sameSolutions("x = x", "0 = 0"));
        assertFalse(EquationChecker.sameSolutions("x = x", "x = x + 1"));
    }

    @Test
    void rejectsUnsupportedMaths() {
        assertThrows(IllegalArgumentException.class,
                () -> EquationChecker.sameSolutions("x*x = 9", "x = 3"));
    }
}