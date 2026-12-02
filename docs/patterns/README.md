# WRAPPED: the design patterns, one walkthrough each

Nine patterns run the game. Each walkthrough says what problem the pattern solves here, which classes play which
role, a small diagram to redraw on a slide, and how to show it live in under a minute.

| Pattern | Walkthrough | Presenter |
|---|---|---|
| Singleton | [singleton.md](singleton.md) | A |
| State | [state.md](state.md) | A |
| Strategy | [strategy.md](strategy.md) | A |
| Template Method | [template-method.md](template-method.md) | A |
| Observer | [observer.md](observer.md) | B |
| Composite | [composite.md](composite.md) | B |
| Decorator | [decorator.md](decorator.md) | B |
| Abstract Factory | [abstract-factory.md](abstract-factory.md) | B |
| Memento | [memento.md](memento.md) | B |

## Demo keys for the presentation

Start the game, choose CONTINUE or a level, then:

- **F1** toggles invincibility (a gold DEMO line appears), so nobody has to be good at the game on stage.
- **F2** fills the sun meter: press **X** (or I) for the Akh form.
- **F3** heals to full.
- **F5 / F6 / F7 / F8** jump straight into the boss room of Sobek, Seth, Anubis or Apep, wearing every relic won so far.
- **ESC** pauses; **F11** toggles fullscreen.

Controls: ZQSD (or the arrows) to move, Space to jump, left click or J for the sword, S + sword to pogo, Shift or K to
dash, E or L for the scarab bolt, X or I for the Akh form, F to rest at a shrine.

## A six-minute running order

1. Title screen, then F7: Anubis (Abstract Factory: a new region family; State: his phases).
2. Fight a little, take a hit: the HUD and the ankh burst react (Observer).
3. F2 then X: the Akh form (State of the prince) and its beam (bigger with the Eye of Ra: Decorator).
4. F8: Apep. Bring him to a quarter: the sun breaks free and the Eye of Ra is wrapped on mid-fight (Decorator, Observer).
5. ESC, RETURN TO TITLE, CONTINUE: the journey comes back exactly (Memento, Singleton).
6. The puppets bending as they move: bones inside bones (Composite).
