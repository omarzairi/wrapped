# Memento: the journey saved and continued

**The problem.** Quitting and coming back must restore the journey exactly (relics, shards, beaten bosses, the last
shrine), but the save file must not reach into the record's private fields or be able to change them.

**Where it lives.**
- Originator: `core/src/main/java/com/wrapped/record/ThothRecord.java` (`save()` makes a memento, `restore()` takes one back).
- Memento: `core/src/main/java/com/wrapped/record/RunMemento.java`, opaque to everyone but the record.
- Caretaker: `core/src/main/java/com/wrapped/record/SaveFile.java`, which writes the memento to disk without knowing what is inside.

**How it works.**
- The record is saved at shrines, checkpoints and milestones; dying does not restore a memento (progress is kept).
- CONTINUE on the title screen reads the file and hands the memento back to the record.

```
 ThothRecord --save()--> RunMemento --write--> SaveFile (wrapped-save.json)
 ThothRecord <--restore()-- RunMemento <--read-- SaveFile
```

**Show it.** Rest at a shrine (F), RETURN TO TITLE, CONTINUE: the prince wakes at that shrine wearing every relic,
and the level cards still count the bosses.
