package com.wrapped.anim;

/** Plays one clip at a time on top of the procedural pose, fading in and out so it never pops. */
public final class ClipPlayer {
    private AnimationClip clip;
    private float time;

    public void play(AnimationClip clip) {
        this.clip = clip;
        this.time = 0;
    }

    public void stop() {
        clip = null;
    }

    public boolean isPlaying() {
        return clip != null;
    }

    public void update(float dt) {
        if (clip == null) return;
        time += dt;
        if (time >= clip.duration()) stop();
    }

    public float weight() {
        if (clip == null) return 0;
        float in = clip.fadeIn() > 0 ? time / clip.fadeIn() : 1;
        float out = clip.fadeOut() > 0 ? (clip.duration() - time) / clip.fadeOut() : 1;
        return Math.max(0, Math.min(1, Math.min(in, out)));
    }

    public void apply(Skeleton skeleton) {
        if (clip == null) return;
        float w = weight();
        for (ClipTrack track : clip.tracks()) {
            Bone bone = skeleton.bone(track.bone());
            float current = bone.get(track.property());
            float sampled = track.sample(time);
            float value = track.mode() == TrackMode.OVERRIDE ? current + (sampled - current) * w : current + sampled * w;
            bone.set(track.property(), value);
        }
    }
}
