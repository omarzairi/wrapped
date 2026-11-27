package com.wrapped.ui;

import java.util.List;

/**
 * A vertical menu: the selection skips items that cannot be chosen and wraps at the ends, and an item that would
 * destroy something (starting over on a saved journey) asks for a second press before it acts.
 */
public final class Menu {
    /** One entry; confirm is the warning shown after a first press, or null for an item that acts at once. */
    public record Item(String id, String label, boolean enabled, String confirm) {
    }

    private final List<Item> items;
    private int selected;
    private boolean armed;

    public Menu(List<Item> items) {
        if (items.stream().noneMatch(Item::enabled)) throw new IllegalArgumentException("a menu needs an item that can be chosen");
        this.items = List.copyOf(items);
        selected = -1;
        move(1);
    }

    public List<Item> items() {
        return items;
    }

    public int selected() {
        return selected;
    }

    public Item current() {
        return items.get(selected);
    }

    /** Moves the selection by one step (dir 1 down, -1 up), skipping items that cannot be chosen. */
    public void move(int dir) {
        int i = selected;
        do {
            i = Math.floorMod(i + dir, items.size());
        } while (!items.get(i).enabled());
        if (i != selected) armed = false;
        selected = i;
    }

    /** Selects an item directly (the mouse over it); disabled items are ignored. */
    public void select(int index) {
        if (index < 0 || index >= items.size() || !items.get(index).enabled() || index == selected) return;
        selected = index;
        armed = false;
    }

    /** Chooses the selected item: its id, or null when this press only raised its warning. */
    public String press() {
        Item item = current();
        if (item.confirm() != null && !armed) {
            armed = true;
            return null;
        }
        armed = false;
        return item.id();
    }

    /** True while a warning waits for the second press. */
    public boolean armed() {
        return armed;
    }
}
