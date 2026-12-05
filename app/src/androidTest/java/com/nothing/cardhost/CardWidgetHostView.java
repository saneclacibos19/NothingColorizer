package com.nothing.cardhost;

import android.content.ComponentName;
import android.content.Context;
import android.widget.FrameLayout;

/** Test-only contract fixture; never included in the application APK. */
public final class CardWidgetHostView extends FrameLayout {
    public static final class Metadata {
        private final ComponentName component;
        Metadata(ComponentName component) { this.component = component; }
        public ComponentName provider() { return component; }
    }
    private final Metadata metadata;
    public CardWidgetHostView(Context context, ComponentName component) {
        super(context); metadata = new Metadata(component);
    }
    public Metadata getAppWidgetInfo() { return metadata; }
}
