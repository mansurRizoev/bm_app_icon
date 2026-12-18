package com.mybabilon.appicon;

import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "BmAppIcon")
public class BmAppIconPlugin extends Plugin {

    private BmAppIcon implementation;

    /** Fires when the whole app (not just one activity) goes to background. */
    private final LifecycleEventObserver backgroundObserver = new LifecycleEventObserver() {
        @Override
        public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
            if (event == Lifecycle.Event.ON_STOP && implementation != null) {
                implementation.applyPending();
            }
        }
    };

    @Override
    public void load() {
        implementation = new BmAppIcon(getContext());
        new Handler(Looper.getMainLooper()).post(() ->
            ProcessLifecycleOwner.get().getLifecycle().addObserver(backgroundObserver)
        );
    }

    @Override
    protected void handleOnDestroy() {
        new Handler(Looper.getMainLooper()).post(() ->
            ProcessLifecycleOwner.get().getLifecycle().removeObserver(backgroundObserver)
        );
        super.handleOnDestroy();
    }

    @PluginMethod
    public void isSupported(PluginCall call) {
        JSObject ret = new JSObject();
        ret.put("value", implementation.isSupported());
        call.resolve(ret);
    }

    @PluginMethod
    public void getName(PluginCall call) {
        JSObject ret = new JSObject();
        ret.put("value", implementation.getCurrent());
        String pending = implementation.getPending();
        ret.put("pending", pending != null ? pending : JSObject.NULL);
        call.resolve(ret);
    }

    @PluginMethod
    public void getAvailableIcons(PluginCall call) {
        JSObject ret = new JSObject();
        ret.put("icons", new JSArray(implementation.getAvailableIcons()));
        call.resolve(ret);
    }

    @PluginMethod
    public void change(PluginCall call) {
        String name = call.getString("name");
        if (name == null || name.isEmpty()) {
            call.reject("Option 'name' is required", "UNKNOWN_ICON");
            return;
        }
        doChange(call, name, Boolean.TRUE.equals(call.getBoolean("immediate", false)));
    }

    @PluginMethod
    public void reset(PluginCall call) {
        doChange(call, BmAppIcon.DEFAULT_ICON, Boolean.TRUE.equals(call.getBoolean("immediate", false)));
    }

    private void doChange(PluginCall call, String name, boolean immediate) {
        if (!implementation.isSupported()) {
            call.reject("No AppIcon_* activity-alias declared in AndroidManifest.xml", "UNSUPPORTED");
            return;
        }
        if (!implementation.hasIcon(name)) {
            call.reject("Icon '" + name + "' is not bundled in the app", "UNKNOWN_ICON");
            return;
        }

        JSObject ret = new JSObject();
        if (name.equals(implementation.getCurrent())) {
            implementation.clearPending(); // cancels an older scheduled change
            ret.put("applied", true);
            ret.put("pending", false);
            call.resolve(ret);
            return;
        }

        if (immediate) {
            try {
                implementation.clearPending();
                implementation.apply(name);
            } catch (Exception e) {
                call.reject("Failed to change icon: " + e.getMessage(), "FAILED", e);
                return;
            }
            ret.put("applied", true);
            ret.put("pending", false);
        } else {
            implementation.setPending(name);
            ret.put("applied", false);
            ret.put("pending", true);
        }
        call.resolve(ret);
    }
}
