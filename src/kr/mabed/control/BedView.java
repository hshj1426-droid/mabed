package kr.mabed.control;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** 세련된 곡선형 모션베드 옆모습 일러스트 + 무드등 바닥 은은한 빛 */
public class BedView extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int cFrame, cAccent, cFloor;
    private int cBed;
    private int head = 0, leg = 0, headTarget = -1, legTarget = -1;
    private float curHead = 0f, curLeg = 0f;
    private boolean initialized = false;
    private boolean mini = false;
    private boolean moodOn = false;

    public BedView(Context c, int frame, int bed, int accent, int floor) {
        super(c);
        cFrame = frame; cBed = bed; cAccent = accent; cFloor = floor;
    }

    /** 자세 버튼에 들어가는 작은 그림 */
    public void mini(int h, int l) {
        mini = true; head = h; leg = l; curHead = h; curLeg = l; initialized = true;
        invalidate();
    }

    public void setBedColor(int color) {
        if (cBed != color) { cBed = color; invalidate(); }
    }

    public void setMoodLight(boolean on) {
        if (moodOn != on) { moodOn = on; invalidate(); }
    }

    public void snap() { initialized = false; }

    public void set(int h, int l, int ht, int lt) {
        if (mini || !initialized) {
            curHead = h; curLeg = l; initialized = true;
            head = h; leg = l; headTarget = ht; legTarget = lt;
            invalidate();
            return;
        }
        if (h == head && l == leg && ht == headTarget && lt == legTarget) return;
        head = h; leg = l; headTarget = ht; legTarget = lt;
        invalidate();
    }

    private static int alpha(int color, int a) { return (color & 0x00FFFFFF) | (a << 24); }

    private void ghost(Canvas c, float x, float y, float len, float deg, boolean left, float thick) {
        double r = Math.toRadians(deg);
        float dx = (float) (Math.cos(r) * len) * (left ? -1 : 1);
        float dy = (float) (Math.sin(r) * len);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(2f, thick * 0.20f));
        p.setColor(alpha(cAccent, 150));
        p.setPathEffect(new DashPathEffect(new float[]{ thick * 0.48f, thick * 0.42f }, 0));
        c.drawLine(x, y, x + dx, y - dy, p);
        p.setPathEffect(null);
    }

    @Override protected void onDraw(Canvas c) {
        float W = getWidth(), H = getHeight();
        if (W <= 0 || H <= 0) return;

        float baseY = H * (mini ? 0.64f : 0.67f);
        float cx = W * 0.5f;
        float thick = Math.max(mini ? 4.2f : 12f, H * (mini ? 0.14f : 0.088f));
        float room = baseY - thick * 0.72f;
        float midHalf = W * (mini ? 0.09f : 0.10f);
        float headLen = Math.min(W * (mini ? 0.285f : 0.265f), room * 0.94f);
        float legLen  = Math.min(W * (mini ? 0.245f : 0.215f), room * 0.94f);
        float hx = cx - midHalf, lx = cx + midHalf;

        float drawHead = mini ? head : curHead;
        float drawLeg = mini ? leg : curLeg;
        boolean moving = false;
        if (!mini) {
            float dh = head - curHead, dl = leg - curLeg;
            if (Math.abs(dh) < 0.25f) curHead = head;
            else { curHead += dh * 0.22f; moving = true; }
            if (Math.abs(dl) < 0.25f) curLeg = leg;
            else { curLeg += dl * 0.22f; moving = true; }
            drawHead = curHead;
            drawLeg = curLeg;
        }

        double hr = Math.toRadians(drawHead), lr = Math.toRadians(drawLeg);
        float hTipX = hx - (float) (Math.cos(hr) * headLen);
        float hTipY = baseY - (float) (Math.sin(hr) * headLen);
        float lTipX = lx + (float) (Math.cos(lr) * legLen);
        float lTipY = baseY - (float) (Math.sin(lr) * legLen);

        if (mini) {
            // 미니 아이콘: 매끈한 곡선 실루엣 + 하단 기준선
            Path path = new Path();
            path.moveTo(hTipX, hTipY);
            path.lineTo(hx, baseY);
            path.lineTo(lx, baseY);
            path.lineTo(lTipX, lTipY);

            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setPathEffect(new CornerPathEffect(thick * 0.55f));
            p.setStrokeWidth(thick);
            p.setColor(cBed);
            c.drawPath(path, p);
            p.setPathEffect(null);

            p.setStrokeWidth(Math.max(1.5f, thick * 0.26f));
            p.setColor(alpha(cBed, 95));
            float by = baseY + thick * 0.72f;
            c.drawLine(W * 0.22f, by, W * 0.78f, by, p);
            return;
        }

        // 1. 바닥 은은한 빛 / 깊이감 그림자
        float floorY = H * 0.90f;
        p.setStyle(Paint.Style.FILL);
        if (moodOn) {
            p.setShader(new RadialGradient(cx, floorY - H * 0.03f, W * 0.38f,
                    new int[]{ 0x66E6B980, 0x24E6B980, 0x00E6B980 },
                    new float[]{ 0f, 0.52f, 1f }, Shader.TileMode.CLAMP));
            c.drawOval(new RectF(W * 0.12f, H * 0.77f, W * 0.88f, H * 0.98f), p);
        } else {
            p.setShader(new RadialGradient(cx, floorY, W * 0.36f,
                    new int[]{ 0x45000000, 0x166EA8FE, 0x00000000 },
                    new float[]{ 0f, 0.55f, 1f }, Shader.TileMode.CLAMP));
            c.drawOval(new RectF(W * 0.14f, H * 0.82f, W * 0.86f, H * 0.97f), p);
        }
        p.setShader(null);

        // 2. 미니멀 헤드보드 & 플랫폼 프레임
        float railTop = baseY + thick * 0.42f;
        float railH = Math.max(8f, thick * 0.62f);
        float railL = W * 0.21f, railR = W * 0.79f;

        // 왼쪽 슬림 헤드보드
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF1A212D);
        RectF hb = new RectF(railL - thick * 0.38f, baseY - thick * 2.25f, railL + thick * 0.28f, floorY);
        c.drawRoundRect(hb, thick * 0.30f, thick * 0.30f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.2f, thick * 0.08f));
        p.setColor(0x28FFFFFF);
        c.drawRoundRect(hb, thick * 0.30f, thick * 0.30f, p);

        // 다리 기둥
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(4f, thick * 0.34f));
        p.setColor(0xFF2D3646);
        c.drawLine(W * 0.28f, railTop + railH * 0.6f, W * 0.265f, floorY, p);
        c.drawLine(W * 0.72f, railTop + railH * 0.6f, W * 0.735f, floorY, p);

        // 무드등 켜졌을 때 프레임 아래 따뜻한 LED 바
        if (moodOn) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2.5f, thick * 0.22f));
            p.setColor(0xD8E6B980);
            c.drawLine(railL + thick * 0.4f, railTop + railH + thick * 0.06f,
                    railR - thick * 0.4f, railTop + railH + thick * 0.06f, p);
        }

        // 플랫폼 프레임 바
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF202735);
        RectF rail = new RectF(railL, railTop, railR, railTop + railH);
        c.drawRoundRect(rail, railH * 0.45f, railH * 0.45f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, thick * 0.07f));
        p.setColor(0x22FFFFFF);
        c.drawLine(railL + railH * 0.5f, railTop, railR - railH * 0.5f, railTop, p);

        // 3. 목표 위치 안내(점선)
        if (headTarget >= 0 && headTarget != head) ghost(c, hx, baseY, headLen, headTarget, true, thick);
        if (legTarget >= 0 && legTarget != leg)   ghost(c, lx, baseY, legLen, legTarget, false, thick);

        // 4. 곡선형 3D 입체 매트리스
        Path mat = new Path();
        mat.moveTo(hTipX, hTipY);
        mat.lineTo(hx, baseY);
        mat.lineTo(lx, baseY);
        mat.lineTo(lTipX, lTipY);

        PathEffect curve = new CornerPathEffect(thick * 0.85f);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setPathEffect(curve);

        // 아래쪽 깊이 그림자
        c.save();
        c.translate(0, thick * 0.14f);
        p.setShader(null);
        p.setStrokeWidth(thick * 1.04f);
        p.setColor(0xFF1B2230);
        c.drawPath(mat, p);
        c.restore();

        // 메인 매트리스(상단 밝은 티타늄 ~ 하단 쿨 슬레이트 그라데이션)
        p.setShader(new LinearGradient(0, baseY - headLen * 0.7f, 0, baseY + thick * 0.6f,
                0xFFEAF0F8, 0xFF9AA7BD, Shader.TileMode.CLAMP));
        p.setStrokeWidth(thick);
        c.drawPath(mat, p);

        // 윗면 소프트 광택 하이라이트
        c.save();
        c.translate(0, -thick * 0.24f);
        p.setShader(null);
        p.setStrokeWidth(thick * 0.22f);
        p.setColor(0x52FFFFFF);
        c.drawPath(mat, p);
        c.restore();
        p.setPathEffect(null);

        // 5. 베개 — 등판 윗면에 자연스럽게
        float dx = (float) -Math.cos(hr), dy = (float) -Math.sin(hr);
        float nx = (float) Math.sin(hr),  ny = (float) -Math.cos(hr);
        float px = hx + dx * headLen * 0.72f + nx * thick * 0.48f;
        float py = baseY + dy * headLen * 0.72f + ny * thick * 0.48f;
        float ex = dx * headLen * 0.14f, ey = dy * headLen * 0.14f;

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(thick * 0.48f);
        p.setColor(0x40000000);
        c.drawLine(px - ex, py - ey + thick * 0.08f, px + ex, py + ey + thick * 0.08f, p);
        p.setStrokeWidth(thick * 0.42f);
        p.setColor(0xFFF9FBFF);
        c.drawLine(px - ex, py - ey, px + ex, py + ey, p);

        if (moving) postInvalidateOnAnimation();
    }
}
