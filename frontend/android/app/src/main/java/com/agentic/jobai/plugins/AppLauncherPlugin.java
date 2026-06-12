package com.agentic.jobai.plugins;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Toast;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "NaukriLauncher")
public class AppLauncherPlugin extends Plugin {

    @PluginMethod
    public void checkAppInstalled(PluginCall call) {
        String packageName = call.getString("packageName");
        if (packageName == null) {
            call.reject("Must provide a package name");
            return;
        }

        Context context = getContext();
        PackageManager pm = context.getPackageManager();
        boolean isInstalled;
        try {
            pm.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES);
            isInstalled = true;
        } catch (PackageManager.NameNotFoundException e) {
            isInstalled = false;
        }

        JSObject ret = new JSObject();
        ret.put("installed", isInstalled);
        call.resolve(ret);
    }

    @PluginMethod
    public void openApp(PluginCall call) {
        String packageName = call.getString("packageName");
        if (packageName == null) {
            call.reject("Must provide a package name");
            return;
        }

        Context context = getContext();
        PackageManager pm = context.getPackageManager();
        Intent intent = pm.getLaunchIntentForPackage(packageName);

        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            Toast.makeText(context, "Opening " + packageName, Toast.LENGTH_SHORT).show();
            call.resolve();
        } else {
            // If not found, redirect to Play Store
            Toast.makeText(context, "App not found, opening Play Store", Toast.LENGTH_SHORT).show();
            try {
                Intent playStoreIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + packageName));
                playStoreIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(playStoreIntent);
                call.resolve();
            } catch (android.content.ActivityNotFoundException anfe) {
                Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + packageName));
                webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(webIntent);
                call.resolve();
            }
        }
    }
    @PluginMethod
    public void startAutomation(PluginCall call) {
        String jobTitle = call.getString("jobTitle", "");
        String location = call.getString("location", "");
        String techStack = call.getString("techStack", "");
        String experience = call.getString("experience", "");
        String resumeOverview = call.getString("resumeOverview", "");
        String geminiApiKey = call.getString("geminiApiKey", "");

        Context context = getContext();
        Intent intent = new Intent("com.agentic.jobai.START_AUTOMATION");
        intent.setPackage(context.getPackageName()); // EXPLICIT ROUTING
        intent.putExtra("jobTitle", jobTitle);
        intent.putExtra("location", location);
        intent.putExtra("techStack", techStack);
        intent.putExtra("experience", experience);
        intent.putExtra("resumeOverview", resumeOverview);
        intent.putExtra("geminiApiKey", geminiApiKey);
        
        context.sendBroadcast(intent);
        Toast.makeText(context, "AI Activation Broadcast Sent!", Toast.LENGTH_LONG).show();
        call.resolve();
    }
}
