// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static uk.blackyt.app.MainActivity.CREAM;
import static uk.blackyt.app.MainActivity.MUTED;
import static uk.blackyt.app.MainActivity.PANEL;

/** Shared local filter and lazy rows. Only visible search or schedule results need views. */
@androidx.media3.common.util.UnstableApi
final class RadarResults extends BaseAdapter {
    final List<Supplier<View>> items = new ArrayList<>();
    final LinearLayout field;
    final ListView list;
    final EditText input;

    RadarResults(MainActivity a, RadarPage page, String description, String initial,
                 Runnable changed, Runnable submitted) {
        field = a.row();
        field.setBackground(a.background(PANEL,15));
        input = new EditText(a);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        input.setTextSize(16);
        input.setContentDescription(description);
        input.setHintTextColor(MUTED);
        input.setTextColor(CREAM);
        input.setPadding(a.dp(13),a.dp(7),0,a.dp(7));
        input.setMinHeight(a.dp(50));
        input.setBackground(null);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        input.setText(initial);
        input.setSelection(input.length());
        field.addView(input,page.weight());
        ImageButton clear = a.iconButton(R.drawable.ic_close,
                "Clear " + description.toLowerCase(java.util.Locale.UK),MUTED);
        clear.setOnClickListener(v -> { input.setText(""); input.requestFocus(); });
        clear.setVisibility(input.length()==0 ? View.INVISIBLE : View.VISIBLE);
        field.addView(clear);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count) {
                clear.setVisibility(s.length()==0 ? View.INVISIBLE : View.VISIBLE);
                changed.run();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        input.setOnEditorActionListener((v,action,key) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            if (submitted == null) hideKeyboard();
            else submitted.run();
            return true;
        });

        list = new ListView(a);
        list.setDivider(new ColorDrawable(Color.TRANSPARENT));
        list.setDividerHeight(a.dp(6));
        list.setSelector(new ColorDrawable(Color.TRANSPARENT));
        list.setItemsCanFocus(true);
        list.setAdapter(this);
        list.setPadding(0,0,0,a.dp(18));
        list.setClipToPadding(false);
    }

    void hideKeyboard() {
        InputMethodManager keyboard = (InputMethodManager)input.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(input.getWindowToken(),0);
        input.clearFocus();
    }

    int topOffset() { return list.getChildCount()>0 ? list.getChildAt(0).getTop() : 0; }

    void display(int first, int top) {
        notifyDataSetChanged();
        list.setSelectionFromTop(Math.min(Math.max(0,first),Math.max(0,items.size()-1)),top);
    }

    @Override public int getCount() { return items.size(); }
    @Override public Object getItem(int position) { return items.get(position); }
    @Override public long getItemId(int position) { return position; }
    @Override public View getView(int position, View convertView, ViewGroup parent) {
        return items.get(position).get();
    }
}
