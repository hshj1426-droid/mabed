package kr.mabed.control;

import android.content.Context;
import android.graphics.*;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;

/** 직접 그린 슬라이더 — 둥근 트랙, 큰 손잡이, 목표 위치 눈금 */
public class Slider extends View {

    public interface Listener {
        void onSlide(int value, boolean finished);
        void onCancel();
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int cTrack, cFill, cThumb, cGhost;
    private final float d;
    private int max = 100, value = 0, target = -1;
    private Listener listener;

    public Slider(Context c, int track, int fill, int thumb, int ghost) {
        super(c);
        cTrack = track; cFill = fill; cThumb = thumb; cGhost = ghost;
        d = c.getResources().getDisplayMetrics().density;
        setLayoutParams(new LinearLayout.LayoutParams(-1, (int)(46 * d)));
    }

    public void setListener(Listener l) { listener = l; }
    public void setMax(int m) { max = Math.max(1, m); invalidate(); }
    public int getMax() { return max; }
    public int getValue() { return value; }
    public void setValue(int v) { int n = clamp(v); if (n != value) { value = n; invalidate(); } }
    public void setTarget(int t) { if (t != target) { target = t; invalidate(); } }

    private int clamp(int v) { return v < 0 ? 0 : (v > max ? max : v); }
    private float thumbR() { return 13 * d; }
    private float left()  { return thumbR() + 2 * d; }
    private float right() { return getWidth() - thumbR() - 2 * d; }
    private float xOf(int v) { return left() + (right() - left()) * ((float) v / max); }

    @Override protected void onDraw(Canvas c) {
        float cy = getHeight() / 2f, h = 9 * d;
        float l = left(), r = right();
        if (r <= l) return;

        p.setStyle(Paint.Style.FILL);
        p.setColor(cTrack);
        c.drawRoundRect(new RectF(l - h/2, cy - h/2, r + h/2, cy + h/2), h/2, h/2, p);

        float tx = xOf(value);
        p.setColor(cFill);
        c.drawRoundRect(new RectF(l - h/2, cy - h/2, tx, cy + h/2), h/2, h/2, p);

        if (target >= 0 && target != value) {
            float gx = xOf(clamp(target));
            p.setColor((cGhost & 0x00FFFFFF) | 0x99000000);
            c.drawRoundRect(new RectF(gx - 1.6f*d, cy - h*1.05f, gx + 1.6f*d, cy + h*1.05f), 2*d, 2*d, p);
        }

        float tr = drag ? 14.5f * d : thumbR();
        if (drag) {
            p.setColor((cFill & 0x00FFFFFF) | 0x2E000000);
            c.drawCircle(tx, cy, 20f * d, p);
        }
        p.setColor(0x26000000);
        c.drawCircle(tx, cy + 1.6f*d, tr, p);
        p.setColor(cThumb);
        c.drawCircle(tx, cy, tr, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * d);
        p.setColor(cTrack);
        c.drawCircle(tx, cy, tr - 0.6f * d, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(cFill);
        c.drawCircle(tx, cy, tr * 0.40f, p);
    }

    // 옆으로 끌었을 때만 조절로 친다. 화면을 위아래로 넘기다 스친 것·톡 친 것은 무시한다 (침대가 멋대로 움직이지 않게)
    private float downX, downY;
    private boolean drag = false;
    private int before = 0;
    private int lastHapticBucket = -1;

    private void vibe(int kind) {
        try { performHapticFeedback(kind); } catch (Throwable ignored) {}
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float w = right() - left();
        if (w <= 0) return false;
        int v = clamp(Math.round((e.getX() - left()) / w * max));
        int stepBucket = Math.max(1, max / 16);
        float slop = 8 * d;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX(); downY = e.getY();
                drag = false;
                before = value;
                lastHapticBucket = v / stepBucket;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!drag) {
                    float dx = Math.abs(e.getX() - downX), dy = Math.abs(e.getY() - downY);
                    if (dx > slop && dx > dy) {
                        drag = true;
                        vibe(HapticFeedbackConstants.VIRTUAL_KEY);
                        invalidate();
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    } else return true;   // 아직 방향을 모른다 — 세로면 스크롤이 가져간다
                }
                if (v / stepBucket != lastHapticBucket) {
                    lastHapticBucket = v / stepBucket;
                    vibe(HapticFeedbackConstants.CLOCK_TICK);
                }
                setValue(v);
                if (listener != null) listener.onSlide(v, false);
                return true;
            case MotionEvent.ACTION_UP:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                if (drag) {
                    drag = false;
                    vibe(HapticFeedbackConstants.VIRTUAL_KEY);
                    invalidate();
                    setValue(v);
                    if (listener != null) listener.onSlide(v, true);
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                if (drag) {
                    drag = false;
                    invalidate();
                    setValue(before);          // 끌다가 취소되면 명령을 보내지 않고 되돌린다
                    if (listener != null) listener.onCancel();
                }
                return true;
        }
        return super.onTouchEvent(e);
    }
}
