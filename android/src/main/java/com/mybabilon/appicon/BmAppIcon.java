package com.mybabilon.appicon;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.util.Log;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Switches the launcher icon by enabling one {@code <activity-alias>} and disabling the others.
 *
 * <p>Every icon is an alias named {@code .AppIcon_<name>} that targets the main activity and owns
 * the LAUNCHER intent-filter. Exactly one alias must be {@code android:enabled="true"} in the
 * manifest (normally {@code .AppIcon_default}); the main activity itself must NOT have the
 * LAUNCHER filter, otherwise the launcher shows two icons.
 */
public class BmAppIcon {

    static final String TAG = "BmAppIcon";
    static final String ALIAS_PREFIX = "AppIcon_";
    static final String DEFAULT_ICON = "default";

    private static final String PREFS = "bm_app_icon";
    private static final String KEY_PENDING = "pending";

    private final Context context;
    private final PackageManager pm;

    public BmAppIcon(Context context) {
        this.context = context.getApplicationContext();
        this.pm = this.context.getPackageManager();
    }

    /** icon name -> alias activity info, in manifest order. */
    Map<String, ActivityInfo> getAliases() {
        Map<String, ActivityInfo> result = new LinkedHashMap<>();
        try {
            PackageInfo info = pm.getPackageInfo(
                context.getPackageName(),
                PackageManager.GET_ACTIVITIES | PackageManager.MATCH_DISABLED_COMPONENTS
            );
            if (info.activities == null) {
                return result;
            }
            for (ActivityInfo activity : info.activities) {
                if (activity.targetActivity == null) {
                    continue; // a real activity, not an alias
                }
                String simpleName = activity.name.substring(activity.name.lastIndexOf('.') + 1);
                if (simpleName.startsWith(ALIAS_PREFIX)) {
                    result.put(simpleName.substring(ALIAS_PREFIX.length()), activity);
                }
            }
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "Cannot read own package info", e);
        }
        return result;
    }

    boolean isSupported() {
        return !getAliases().isEmpty();
    }

    List<String> getAvailableIcons() {
        return new ArrayList<>(getAliases().keySet());
    }

    /** Name of the alias that is enabled now, or {@link #DEFAULT_ICON} if none can be found. */
    String getCurrent() {
        for (Map.Entry<String, ActivityInfo> entry : getAliases().entrySet()) {
            if (isEnabled(entry.getValue())) {
                return entry.getKey();
            }
        }
        return DEFAULT_ICON;
    }

    private boolean isEnabled(ActivityInfo alias) {
        int state = pm.getComponentEnabledSetting(new ComponentName(context, alias.name));
        if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            return true;
        }
        if (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
            return alias.enabled; // value of android:enabled in the manifest
        }
        return false;
    }

    boolean hasIcon(String name) {
        return getAliases().containsKey(name);
    }

    /**
     * Enables the alias of {@code name} and disables every other one. The new alias is enabled
     * first so that the launcher never ends up with zero entries for the app.
     */
    synchronized void apply(String name) {
        Map<String, ActivityInfo> aliases = getAliases();
        ActivityInfo target = aliases.get(name);
        if (target == null) {
            Log.w(TAG, "Unknown icon '" + name + "', nothing to apply");
            return;
        }
        setState(target, PackageManager.COMPONENT_ENABLED_STATE_ENABLED);
        for (Map.Entry<String, ActivityInfo> entry : aliases.entrySet()) {
            if (!entry.getKey().equals(name)) {
                setState(entry.getValue(), PackageManager.COMPONENT_ENABLED_STATE_DISABLED);
            }
        }
        Log.i(TAG, "Launcher icon switched to '" + name + "'");
    }

    private void setState(ActivityInfo alias, int state) {
        ComponentName component = new ComponentName(context, alias.name);
        if (pm.getComponentEnabledSetting(component) != state) {
            pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP);
        }
    }

    // --- pending change, applied when the whole app goes to background ---

    private SharedPreferences prefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    String getPending() {
        return prefs().getString(KEY_PENDING, null);
    }

    void setPending(String name) {
        prefs().edit().putString(KEY_PENDING, name).apply();
    }

    void clearPending() {
        prefs().edit().remove(KEY_PENDING).apply();
    }

    /** Applies the pending icon, if any. Safe to call often. */
    synchronized void applyPending() {
        String pending = getPending();
        if (pending == null) {
            return;
        }
        try {
            if (hasIcon(pending) && !pending.equals(getCurrent())) {
                apply(pending);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to apply pending icon '" + pending + "'", e);
        } finally {
            clearPending();
        }
    }
}
