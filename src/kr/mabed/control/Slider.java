package kr.mabed.control;

import android.content.Context;
import android.graphics.*;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;

/** 애플 홈·테슬라 스타일 채움 바 슬라이더 (옆으로 끌 때만 반응) */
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
    private final Path clip = new Path();

    public Slider(Context c, int track, int fill, int thumb, int ghost) {
        super(c);
        cTrack = track; cFill = fill; cThumb = thumb; cGhost = ghost;
        d = c.getResources().getDisplayMetrics().density;
        setLayoutParams(new LinearLayout.LayoutParams(-1, (int)(44 * d)));
    }

    public void setListener(Listener l) { listener = l; }
    public void setMax(int m) { max = Math.max(1, m); invalidate(); }
    public int getMax() { return max; }
    public int getValue() { return value; }
    public void setValue(int v) { int n = clamp(v); if (n != value) { value = n; invalidate(); } }
    public void setTarget(int t) { if (t != target) { target = t; invalidate(); } }

    private int clamp(int v) { return v < 0 ? 0 : (v > max ? max : v); }
    private float pad()   { return 2 * d; }
    private float left()  { return pad(); }
    private float right() { return getWidth() - pad(); }
    private float xOf(int v) { return left() + (right() - left()) * ((float) v / max); }

    @Override protected void onDraw(Canvas c) {
        float W = getWidth(), H = getHeight();
        float l = left(), r = right();
        if (r <= l || H <= 0) return;

        float top = 2 * d, bot = H - 2 * d, rad = 14 * d;
        RectF trackRect = new RectF(l, top, r, bot);

        // 트랙 배경
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(cTrack);
        c.drawRoundRect(trackRect, rad, rad, p);

        // 트랙 안쪽으로만 깔끔하게 잘라서 채우기
        clip.reset();
        clip.addRoundRect(trackRect, rad, rad, Path.Direction.CW);
        c.save();
        c.clipPath(clip);

        float frac = (float) value / max;
        float tx = l + (r - l) * frac;
        if (value > 0) {
            float fillEnd = Math.max(l + 18 * d, tx);
            int cLeft = Color.argb(255,
                    Math.max(0, (int)(Color.red(cFill) * 0.68f)),
                    Math.max(0, (int)(Color.green(cFill) * 0.78f)),
                    Math.min(255, (int)(Color.blue(cFill) * 0.92f)));
            int cRight = drag ? 0xFF8CBAFF : cFill;
            p.setShader(new LinearGradient(l, 0, fillEnd, 0, cLeft, cRight, Shader.TileMode.CLAMP));
            c.drawRect(l, top, fillEnd, bot, p);
            p.setShader(null);

            // 채움 끝 손잡이 막대
            float gx = Math.min(r - 9 * d, fillEnd - 9 * d);
            float gw = drag ? 2.2f * d : 1.75f * d;
            float gh = drag ? 10.5f * d : 8.5f * d;
            p.setColor(drag ? 0xFFFFFFFF : 0xCCFFFFFF);
            c.drawRoundRect(new RectF(gx - gw, H / 2f - gh, gx + gw, H / 2f + gh), gw, gw, p);
        } else {
            // 0일 때도 왼쪽 끝에 은은한 손잡이 표시
            float gx = l + 10 * d;
            p.setColor(0x55FFFFFF);
            c.drawRoundRect(new RectF(gx - 1.6f * d, H / 2f - 7.5f * d, gx + 1.6f * d, H / 2f + 7.5f * d),
                    1.6f * d, 1.6f * d, p);
        }

        // 목표 위치 눈금
        if (target >= 0 && target != value) {
            float mx = Math.max(l + 4 * d, Math.min(r - 4 * d, xOf(clamp(target))));
            p.setColor((cGhost & 0x00FFFFFF) | 0xDD000000);
            c.drawRoundRect(new RectF(mx - 1.4f * d, top + 5 * d, mx + 1.4f * d, bot - 5 * d),
                    1.4f * d, 1.4f * d, p);
        }

        c.restore();

        // 아주 얇은 유리 테두리
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, 0.9f * d));
        p.setColor(drag ? 0x38FFFFFF : 0x16FFFFFF);
        c.drawRoundRect(trackRect, rad, rad, p);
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
