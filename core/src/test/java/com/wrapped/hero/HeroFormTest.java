package com.wrapped.hero;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HeroFormTest {
    @Test
    void eachStateReportsItsTypedForm() {
        assertEquals(HeroForm.KA, new KaState().form());
        assertEquals(HeroForm.SHEUT, new SheutState().form());
        assertEquals(HeroForm.BA, new BaState().form());
        assertEquals("SHEUT", new SheutState().id());
    }
}
