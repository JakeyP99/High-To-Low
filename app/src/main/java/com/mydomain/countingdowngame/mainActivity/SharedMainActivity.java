package com.mydomain.countingdowngame.mainActivity;

import android.os.Bundle;
import android.util.TypedValue;
import android.widget.TextView;

import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.utils.ButtonUtilsActivity;

public class SharedMainActivity extends ButtonUtilsActivity {

    public MainActivityDialog mainActivityDialog;

    public static void setTextViewSizeBasedOnInt(TextView textView, String text) {
        // Not scaled with the phone's font size, so nine digits always fit inside the ring
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, getNumberSize(text));
    }

    static float getNumberSize(String number) {
        return Math.min(80f, 270f / number.length());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainActivityDialog = new MainActivityDialog(this, btnUtils);
    }

    public static class TextSizeCalculatorPlayerName {
        public static int calculateTextSizeBasedOnCharacterCount(String text) {
            int textSize;
            int charCount = text.length();
            if (charCount >= 15) {
                textSize = 30;
            } else {
                textSize = 35;
            }
            return textSize;
        }
    }

    public static class TextSizeCalculatorQuizAnswers {
        public static int calculateTextSizeBasedOnCharacterCount(String text) {
            int textSize;
            int charCount = text.length();
            if (charCount <= 10) {
                textSize = 25;
            } else if (charCount <= 20) {
                textSize = 20;
            } else {
                textSize = 15;
            }
            return textSize;
        }
    }

    public static class TextSizeCalculatorQuizQuestion {
        public static int calculateTextSizeBasedOnCharacterCount(String text) {
            int textSize;
            int charCount = text.length();
            if (charCount <= 75) {
                textSize = 24;
            } else if (charCount <= 110) {
                textSize = 22;
            } else {
                textSize = 20;
            }
            return textSize;
        }
    }
}
