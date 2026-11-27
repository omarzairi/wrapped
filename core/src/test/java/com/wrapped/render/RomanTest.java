package com.wrapped.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RomanTest {
    @Test
    void writesSmallNumbersAsOnATempleWall() {
        assertEquals("I", Roman.numeral(1));
        assertEquals("III", Roman.numeral(3));
        assertEquals("IV", Roman.numeral(4));
        assertEquals("IX", Roman.numeral(9));
        assertEquals("XIV", Roman.numeral(14));
        assertEquals("XL", Roman.numeral(40));
    }

    @Test
    void zeroAndBelowStayArabic() {
        assertEquals("0", Roman.numeral(0));
        assertEquals("-2", Roman.numeral(-2));
    }
}
