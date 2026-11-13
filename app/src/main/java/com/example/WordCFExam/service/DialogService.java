package com.example.WordCFExam.service;

import android.app.AlertDialog;
import android.content.Context;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.WordCFExam.R;

public final class DialogService {

    private DialogService() {
    }

    public static void showError(Context context, String message) {
        TextView messageView = new TextView(context);
        messageView.setText(message);
        messageView.setTextAppearance(android.R.style.TextAppearance_Material_Body1);
        messageView.setTextIsSelectable(true);
        messageView.setHorizontallyScrolling(true);

        HorizontalScrollView horizontalScroll = new HorizontalScrollView(context);
        horizontalScroll.addView(messageView, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView verticalScroll = new ScrollView(context);
        int padding = Math.round(16 * context.getResources().getDisplayMetrics().density);
        verticalScroll.setPadding(padding, padding, padding, padding);
        verticalScroll.addView(horizontalScroll, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(R.string.error_dialog_title)
                .setView(verticalScroll)
                .setPositiveButton(android.R.string.ok, null)
                .create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }

    public static void showError(Context context, Throwable error) {
        showError(context, Log.getStackTraceString(error));
    }
}
