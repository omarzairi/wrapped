package com.wrapped.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuTest {
    private static Menu title(boolean saved) {
        return new Menu(List.of(
                new Menu.Item("continue", "CONTINUE", saved, null),
                new Menu.Item("new", "NEW JOURNEY", true, saved ? "PRESS AGAIN TO ERASE YOUR JOURNEY" : null),
                new Menu.Item("levels", "LEVELS", true, null),
                new Menu.Item("quit", "QUIT", true, null)));
    }

    @Test
    void menuSkipsDisabledItems() {
        Menu menu = title(false);
        assertEquals("new", menu.current().id(), "starts on the first item that can be chosen");
        menu.move(-1);
        assertEquals("quit", menu.current().id(), "wraps past the disabled CONTINUE");
        menu.move(1);
        assertEquals("new", menu.current().id());
        menu.select(0);
        assertEquals("new", menu.current().id(), "pointing at a disabled item does not select it");
    }

    @Test
    void newJourneyNeedsSecondPressWhenASaveExists() {
        Menu menu = title(true);
        assertEquals("continue", menu.current().id());
        menu.move(1);
        assertNull(menu.press(), "the first press only warns");
        assertTrue(menu.armed());
        assertEquals("new", menu.press(), "the second press starts over");
        menu.press();
        menu.move(1);
        assertFalse(menu.armed(), "moving away takes the warning back");
        menu.move(-1);
        assertNull(menu.press());
    }

    @Test
    void withoutASaveNewJourneyStartsAtOnce() {
        assertEquals("new", title(false).press());
    }
}
