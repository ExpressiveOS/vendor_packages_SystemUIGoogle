package com.google.android.systemui.smartspace.uitemplate;

import android.app.smartspace.SmartspaceTarget;
import android.app.smartspace.uitemplatedata.CarouselTemplateData;
import android.content.Context;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.Constraints;

import com.android.systemui.plugins.BcSmartspaceDataPlugin;

import com.google.android.systemui.res.R;
import com.google.android.systemui.smartspace.BcSmartSpaceUtil;
import com.google.android.systemui.smartspace.BcSmartspaceCardSecondary;
import com.google.android.systemui.smartspace.BcSmartspaceTemplateDataUtils;
import com.google.android.systemui.smartspace.logging.BcSmartspaceCardLoggerUtil;
import com.google.android.systemui.smartspace.logging.BcSmartspaceCardLoggingInfo;

import java.util.List;

public class CarouselTemplateCard extends BcSmartspaceCardSecondary {
    public CarouselTemplateCard(Context context) {
        super(context);
    }

    @Override
    public final void onFinishInflate() {
        super.onFinishInflate();
        ConstraintLayout[] columns = new ConstraintLayout[4];
        for (int i = 0; i < 4; i++) {
            ConstraintLayout column =
                    (ConstraintLayout)
                            ViewGroup.inflate(
                                    getContext(),
                                    R.layout.smartspace_carousel_column_template_card,
                                    null);
            column.setId(View.generateViewId());
            columns[i] = column;
        }
        for (int i = 0; i < 4; i++) {
            Constraints.LayoutParams params = new Constraints.LayoutParams(-2, 0);
            ConstraintLayout prevColumn = i > 0 ? columns[i - 1] : null;
            ConstraintLayout nextColumn = i < 3 ? columns[i + 1] : null;
            if (i == 0) {
                params.startToStart = 0;
                params.horizontalChainStyle = 1;
            } else {
                params.startToEnd = prevColumn.getId();
            }
            if (i == 3) {
                params.endToEnd = 0;
            } else {
                params.endToStart = nextColumn.getId();
            }
            params.topToTop = 0;
            params.bottomToBottom = 0;
            addView(columns[i], params);
        }
    }

    @Override
    public final void resetUi() {
        for (int i = 0; i < getChildCount(); i++) {
            View column = getChildAt(i);
            BcSmartspaceTemplateDataUtils.updateVisibility(
                    column.findViewById(R.id.upper_text), View.GONE);
            BcSmartspaceTemplateDataUtils.updateVisibility(
                    column.findViewById(R.id.icon), View.GONE);
            BcSmartspaceTemplateDataUtils.updateVisibility(
                    column.findViewById(R.id.lower_text), View.GONE);
        }
    }

    @Override
    public final boolean setSmartspaceActions(
            SmartspaceTarget target,
            BcSmartspaceDataPlugin.SmartspaceEventNotifier eventNotifier,
            BcSmartspaceCardLoggingInfo loggingInfo) {
        if (!(target.getTemplateData() instanceof CarouselTemplateData)) {
            Log.w("CarouselTemplateCard", "TemplateData is not CarouselTemplateData");
            return false;
        }
        CarouselTemplateData templateData = (CarouselTemplateData) target.getTemplateData();
        if (!BcSmartspaceCardLoggerUtil.containsValidTemplateType(templateData)
                || templateData.getCarouselItems() == null) {
            Log.w(
                    "CarouselTemplateCard",
                    "CarouselTemplateData is null or has no CarouselItem or invalid template type");
            return false;
        }
        List<CarouselTemplateData.CarouselItem> filteredItems =
                templateData.getCarouselItems().stream()
                        .filter(
                                item ->
                                        item != null
                                                && item.getImage() != null
                                                && item.getLowerText() != null
                                                && item.getUpperText() != null)
                        .collect(java.util.stream.Collectors.toList());
        int maxColumns = Math.min(4, getChildCount());
        int visibleCount = Math.min(filteredItems.size(), maxColumns);
        if (visibleCount == 0) {
            return false;
        }
        if (visibleCount < maxColumns) {
            Log.w(
                    "CarouselTemplateCard",
                    "Hiding " + (maxColumns - visibleCount) + " incomplete column(s).");
        }
        for (int i = 0; i < maxColumns; i++) {
            BcSmartspaceTemplateDataUtils.updateVisibility(
                    getChildAt(i), i < visibleCount ? View.VISIBLE : View.GONE);
        }
        if (maxColumns > 0
                && getChildAt(0).getLayoutParams() instanceof ConstraintLayout.LayoutParams) {
            ((ConstraintLayout.LayoutParams) getChildAt(0).getLayoutParams())
                    .horizontalChainStyle = visibleCount == 4 ? 1 : 0;
        }
        for (int i = 0; i < visibleCount; i++) {
            View column = getChildAt(i);
            CarouselTemplateData.CarouselItem item = filteredItems.get(i);
            TextView upperText = column.findViewById(R.id.upper_text);
            ImageView icon = column.findViewById(R.id.icon);
            TextView lowerText = column.findViewById(R.id.lower_text);
            BcSmartspaceTemplateDataUtils.setText(upperText, item.getUpperText());
            BcSmartspaceTemplateDataUtils.updateVisibility(upperText, View.VISIBLE);
            BcSmartspaceTemplateDataUtils.setIcon(icon, item.getImage());
            BcSmartspaceTemplateDataUtils.updateVisibility(icon, View.VISIBLE);
            BcSmartspaceTemplateDataUtils.setText(lowerText, item.getLowerText());
            BcSmartspaceTemplateDataUtils.updateVisibility(lowerText, View.VISIBLE);
            if (item.getTapAction() != null) {
                BcSmartSpaceUtil.setOnClickListener(
                        column,
                        target,
                        item.getTapAction(),
                        eventNotifier,
                        "CarouselTemplateCard",
                        loggingInfo,
                        i + 1);
            }
        }
        if (templateData.getCarouselAction() != null) {
            BcSmartSpaceUtil.setOnClickListener(
                    this,
                    target,
                    templateData.getCarouselAction(),
                    eventNotifier,
                    "CarouselTemplateCard",
                    loggingInfo,
                    0);
        }
        return true;
    }

    @Override
    public final void setTextColor(int color) {
        for (int i = 0; i < getChildCount(); i++) {
            View column = getChildAt(i);
            TextView upperText = column.findViewById(R.id.upper_text);
            if (upperText != null) {
                upperText.setTextColor(color);
            }
            TextView lowerText = column.findViewById(R.id.lower_text);
            if (lowerText != null) {
                lowerText.setTextColor(color);
            }
        }
    }

    public CarouselTemplateCard(Context context, AttributeSet attrs) {
        super(context, attrs);
    }
}
