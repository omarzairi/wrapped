# Composite: the skeleton every puppet is made of

**The problem.** Every boss and the prince are cut-out puppets: an arm holds a forearm holds a blade. Moving the
shoulder must carry everything below it, and the renderer should draw a whole puppet the same way it draws one bone.

**Where it lives.**
- `core/src/main/java/com/wrapped/anim/Skeleton.java`: the whole puppet.
- `core/src/main/java/com/wrapped/anim/Bone.java`: a node that holds child bones and the painted pieces, which are the leaves.

**How it works.**
- Bones form a tree from the rig files in `assets/boss/*.rig.json`; each bone's transform is relative to its parent.
- `Skeleton.update()` walks the tree once, so turning a parent moves all its children; drawing walks it the same way.

```
 Skeleton
   '-- root
        |-- torso
        |    |-- head -- jaw
        |    '-- armFront -- forearmFront -- khopesh
        '-- legs ...
```

**Show it.** F7: when Anubis raises his khopesh, only his shoulder is rotated: the forearm and blade follow because
they are children in the tree.
