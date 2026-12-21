package com.mydomain.countingdowngame.utils;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

/** A ViewPager as tall as its tallest page. A normal one takes all the height it is offered. */
public class FittingViewPager extends ViewPager {
    public FittingViewPager(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void setAdapter(@Nullable PagerAdapter adapter) {
        if (adapter != null) setOffscreenPageLimit(Math.max(1, adapter.getCount())); // Every page has to exist to be measured
        super.setAdapter(adapter);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        if (MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY) return;

        int pageWidth = MeasureSpec.makeMeasureSpec(getMeasuredWidth() - getPaddingLeft() - getPaddingRight(), MeasureSpec.EXACTLY);
        int tallest = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View page = getChildAt(i);
            page.measure(pageWidth, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            tallest = Math.max(tallest, page.getMeasuredHeight());
        }
        int height = tallest + getPaddingTop() + getPaddingBottom();
        if (MeasureSpec.getMode(heightSpec) == MeasureSpec.AT_MOST) height = Math.min(height, MeasureSpec.getSize(heightSpec));
        super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }
}
