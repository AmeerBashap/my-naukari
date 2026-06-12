package com.agentic.jobai.services;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import android.graphics.Color;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.ScrollView;
import android.widget.LinearLayout;
import java.util.List;

public class NaukriAutomationService extends AccessibilityService {

    private static final String TAG = "NaukriAutomation";
    private boolean isAutomationActive = false;
    
    // Profile Data
    private String targetJobTitle = "";
    private String targetLocation = "";
    private String targetTechStack = "";
    private String targetExperience = "";
    private String resumeOverview = "";
    private String geminiApiKey = "";

    // Screen Logger UI
    private WindowManager windowManager;
    private LinearLayout overlayLayout;
    private TextView screenLogText;
    private ScrollView scrollView;

    // State Machine
    private enum State {
        IDLE,
        FINDING_SEARCH_BAR,
        ENTERING_CRITERIA,
        CLICKING_SEARCH,
        WAITING_FOR_RESULTS,
        CLICKING_JOB,
        READING_JOB,
        WAITING_FOR_EVALUATION,
        APPLYING,
        GOING_BACK
    }
    
    private State currentState = State.IDLE;
    private int currentJobIndex = 0;
    private long lastActionTime = 0;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!isAutomationActive) return;

        // Throttle events to avoid spamming actions (wait 2 seconds between major state transitions)
        if (System.currentTimeMillis() - lastActionTime < 2000) return;

        AccessibilityNodeInfo rootNode = getRootInActiveWindow();
        if (rootNode == null) return;

        switch (currentState) {
            case IDLE:
                // Start looking for the search bar
                currentState = State.FINDING_SEARCH_BAR;
                break;

            case FINDING_SEARCH_BAR:
                if (clickNodeByText(rootNode, "Search jobs here", false) || clickNodeByText(rootNode, "Search", false)) {
                    addScreenLog("Found Search Bar, clicked.");
                    transitionTo(State.ENTERING_CRITERIA);
                } else {
                    if (System.currentTimeMillis() % 10000 < 2000) { // Every 10 seconds print a Toast to avoid spam
                        addScreenLog("Agent: Looking for 'Search'...");
                    }
                }
                break;

            case ENTERING_CRITERIA:
                // The actual hint is "Skills, designations, companies"
                boolean enteredDesignation = enterTextInNode(rootNode, "skills", targetJobTitle);
                if (!enteredDesignation) enteredDesignation = enterTextInNode(rootNode, "designation", targetJobTitle);
                
                boolean enteredLocation = enterTextInNode(rootNode, "location", targetLocation);
                
                // If we entered at least the designation, we can proceed. Sometimes location is pre-filled.
                if (enteredDesignation) {
                    addScreenLog("Entered designation. Moving to CLICKING_SEARCH");
                    transitionTo(State.CLICKING_SEARCH);
                }
                break;

            case CLICKING_SEARCH:
                // Pass true to force a physical screen tap on the blue "Search jobs" button if it's unclickable
                if (clickNodeByText(rootNode, "Search jobs", true) || clickNodeByText(rootNode, "search", true)) {
                    addScreenLog("Clicked Search Jobs button.");
                    transitionTo(State.WAITING_FOR_RESULTS);
                } else {
                    if (System.currentTimeMillis() % 10000 < 2000) {
                        addScreenLog("Agent: Trying to click Search jobs button...");
                    }
                }
                break;

            case WAITING_FOR_RESULTS:
                addScreenLog("Waiting for results... Assuming loaded.");
                transitionTo(State.CLICKING_JOB);
                break;

            case CLICKING_JOB:
                // Find all nodes that contain "Yrs" (Experience), which is present on every job card
                List<AccessibilityNodeInfo> yrsNodes = rootNode.findAccessibilityNodeInfosByText("Yrs");
                java.util.List<AccessibilityNodeInfo> jobCards = new java.util.ArrayList<>();
                
                for (AccessibilityNodeInfo node : yrsNodes) {
                    AccessibilityNodeInfo parent = node;
                    // Walk up to find the clickable container for the job card
                    while (parent != null && !parent.isClickable()) {
                        parent = parent.getParent();
                    }
                    if (parent != null && parent.isClickable() && !jobCards.contains(parent)) {
                        jobCards.add(parent);
                    }
                }
                
                if (jobCards.isEmpty()) {
                    // Jobs might still be loading over the network. Wait up to 15 seconds.
                    if (System.currentTimeMillis() - lastActionTime > 15000) {
                        addScreenLog("Timed out waiting for jobs to load. End.");
                        isAutomationActive = false;
                    } else {
                        if (System.currentTimeMillis() % 4000 < 1000) {
                            addScreenLog("Waiting for job list to load...");
                        }
                    }
                } else if (jobCards.size() > currentJobIndex) {
                    AccessibilityNodeInfo jobToClick = jobCards.get(currentJobIndex);
                    jobToClick.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    addScreenLog("Clicked Job card index " + currentJobIndex);
                    transitionTo(State.READING_JOB);
                } else {
                    addScreenLog("Finished clicking all visible jobs. Need scroll (End for now).");
                    isAutomationActive = false;
                }
                break;

            case READING_JOB:
                takeScreenshotAndAnalyze();
                transitionTo(State.WAITING_FOR_EVALUATION);
                break;

            case APPLYING:
                if (clickNodeByText(rootNode, "Apply", true) || clickNodeByText(rootNode, "Apply Now", true)) {
                    addScreenLog("Clicked Apply!");
                    currentJobIndex++;
                    transitionTo(State.GOING_BACK);
                }
                break;

            case GOING_BACK:
                performGlobalAction(GLOBAL_ACTION_BACK);
                addScreenLog("Pressed Back button.");
                transitionTo(State.CLICKING_JOB);
                break;
        }
    }

    private void transitionTo(State nextState) {
        currentState = nextState;
        lastActionTime = System.currentTimeMillis();
        addScreenLog("Transitioned to state: " + nextState);
    }

    private boolean clickNodeByText(AccessibilityNodeInfo rootNode, String text, boolean forceTap) {
        if (rootNode == null) return false;
        String nodeText = rootNode.getText() != null ? rootNode.getText().toString().toLowerCase() : "";
        String nodeDesc = rootNode.getContentDescription() != null ? rootNode.getContentDescription().toString().toLowerCase() : "";
        String target = text.toLowerCase();

        // Exact match or contains
        if (nodeText.equals(target) || nodeText.contains(target) || nodeDesc.contains(target)) {
            if (rootNode.isClickable()) {
                rootNode.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                return true;
            }
            AccessibilityNodeInfo parent = rootNode.getParent();
            while (parent != null) {
                if (parent.isClickable()) {
                    parent.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    return true;
                }
                parent = parent.getParent();
            }
            
            if (forceTap) {
                return tapNode(rootNode);
            }
        }
        
        for (int i = 0; i < rootNode.getChildCount(); i++) {
            if (clickNodeByText(rootNode.getChild(i), text, forceTap)) return true;
        }
        return false;
    }

    private boolean tapNode(AccessibilityNodeInfo node) {
        if (node == null) return false;
        android.graphics.Rect bounds = new android.graphics.Rect();
        node.getBoundsInScreen(bounds);
        if (bounds.isEmpty() || bounds.centerX() < 0 || bounds.centerY() < 0) return false;
        
        int x = bounds.centerX();
        int y = bounds.centerY();
        
        android.accessibilityservice.GestureDescription.Builder gestureBuilder = new android.accessibilityservice.GestureDescription.Builder();
        android.graphics.Path path = new android.graphics.Path();
        path.moveTo(x, y);
        gestureBuilder.addStroke(new android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 50));
        dispatchGesture(gestureBuilder.build(), null, null);
        return true;
    }

    private boolean enterTextInNode(AccessibilityNodeInfo rootNode, String labelText, String input) {
        if (rootNode == null) return false;
        String nodeText = rootNode.getText() != null ? rootNode.getText().toString().toLowerCase() : "";
        String nodeDesc = rootNode.getContentDescription() != null ? rootNode.getContentDescription().toString().toLowerCase() : "";
        String target = labelText.toLowerCase();

        if (nodeText.contains(target) || nodeDesc.contains(target)) {
            // Aggressive text entry: try this node and all parents
            AccessibilityNodeInfo curr = rootNode;
            while (curr != null) {
                Bundle arguments = new Bundle();
                arguments.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, input);
                boolean success = curr.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments);
                if (success) {
                    return true;
                }
                curr = curr.getParent();
            }
        }
        
        for (int i = 0; i < rootNode.getChildCount(); i++) {
            if (enterTextInNode(rootNode.getChild(i), labelText, input)) return true;
        }
        return false;
    }

    private String extractAllText(AccessibilityNodeInfo node) {
        if (node == null) return "";
        StringBuilder sb = new StringBuilder();
        if (node.getText() != null) sb.append(node.getText()).append(" ");
        if (node.getContentDescription() != null) sb.append(node.getContentDescription()).append(" ");
        
        for (int i = 0; i < node.getChildCount(); i++) {
            sb.append(extractAllText(node.getChild(i)));
        }
        return sb.toString();
    }

    @Override
    public void onInterrupt() {
        Log.e(TAG, "Service Interrupted");
        isAutomationActive = false;
    }

    private android.content.BroadcastReceiver automationReceiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, Intent intent) {
            if ("com.agentic.jobai.START_AUTOMATION".equals(intent.getAction())) {
                isAutomationActive = true;
                targetJobTitle = intent.getStringExtra("jobTitle");
                targetLocation = intent.getStringExtra("location");
                targetTechStack = intent.getStringExtra("techStack");
                targetExperience = intent.getStringExtra("experience");
                resumeOverview = intent.getStringExtra("resumeOverview");
                geminiApiKey = intent.getStringExtra("geminiApiKey");
                
                currentState = State.IDLE;
                currentJobIndex = 0;
                
                Log.d(TAG, "Automation Started via Broadcast. Target: " + targetJobTitle);
                // Flash a toast on the UI thread using a handler
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    android.widget.Toast.makeText(NaukriAutomationService.this, "AI AGENT ACTIVATED: " + targetJobTitle, android.widget.Toast.LENGTH_LONG).show();
                });
            }
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        Log.d(TAG, "Naukri Automation Service Connected");
        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        info.eventTypes = android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED |
                          android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED |
                          android.view.accessibility.AccessibilityEvent.TYPE_VIEW_CLICKED;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS |
                     AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        info.notificationTimeout = 500;
        setServiceInfo(info);
        
        // Register BroadcastReceiver to receive commands from Capacitor Plugin
        android.content.IntentFilter filter = new android.content.IntentFilter("com.agentic.jobai.START_AUTOMATION");
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(automationReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(automationReceiver, filter);
        }

        // Setup Floating Screen Logger
        setupScreenLogger();
    }

    private void setupScreenLogger() {
        try {
            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
            overlayLayout = new LinearLayout(this);
            overlayLayout.setOrientation(LinearLayout.VERTICAL);
            overlayLayout.setBackgroundColor(Color.parseColor("#C0000000")); // 75% Black
            overlayLayout.setPadding(20, 20, 20, 20);

            scrollView = new ScrollView(this);
            screenLogText = new TextView(this);
            screenLogText.setTextColor(Color.GREEN);
            screenLogText.setTextSize(12);
            screenLogText.setText("Agentic Job AI - Screen Logger Initialized\n");
            
            scrollView.addView(screenLogText);
            overlayLayout.addView(scrollView);

            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    400, // Fixed height
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.START;

            windowManager.addView(overlayLayout, params);
        } catch (Exception e) {
            Log.e(TAG, "Failed to setup screen logger", e);
        }
    }

    private void addScreenLog(String message) {
        Log.d(TAG, message);
        
        // Always show a Toast as a fallback in case the overlay is blocked by the OS
        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show();
        });

        if (screenLogText != null) {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                String currentText = screenLogText.getText().toString();
                String[] lines = currentText.split("\n");
                if (lines.length > 20) {
                    // Keep only last 20 lines to prevent memory issues
                    StringBuilder sb = new StringBuilder();
                    for (int i = lines.length - 20; i < lines.length; i++) {
                        sb.append(lines[i]).append("\n");
                    }
                    currentText = sb.toString();
                }
                screenLogText.setText(currentText + message + "\n");
                scrollView.post(() -> scrollView.fullScroll(android.view.View.FOCUS_DOWN));
            });
        }
    }

    @Override
    public boolean onUnbind(Intent intent) {
        try {
            unregisterReceiver(automationReceiver);
        } catch(Exception e) {}
        return super.onUnbind(intent);
    }

    private void evaluateJobViaBackend(final String screenText) {
        new Thread(() -> {
            try {
                // Change URL to your backend (e.g. ngrok or local network IP)
                java.net.URL url = new java.net.URL("http://10.0.2.2:8000/api/agent/evaluate-job/");
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                String jsonInputString = String.format(
                    "{\"job_text\": \"%s\", \"tech_stack\": \"%s\", \"experience\": \"%s\", \"resume_overview\": \"%s\"}",
                    screenText.replace("\"", "\\\"").replace("\n", " "),
                    targetTechStack, targetExperience, resumeOverview
                );

                try(java.io.OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonInputString.getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                int code = conn.getResponseCode();
                if (code == 200) {
                    java.io.InputStream is = conn.getInputStream();
                    java.util.Scanner scanner = new java.util.Scanner(is).useDelimiter("\\A");
                    String response = scanner.hasNext() ? scanner.next() : "";
                    Log.d(TAG, "Backend Response: " + response);

                    if (response.contains("\"apply\":true") || response.contains("\"apply\": true")) {
                        Log.d(TAG, "Backend says APPLY!");
                        transitionTo(State.APPLYING);
                    } else {
                        Log.d(TAG, "Backend says SKIP.");
                        transitionTo(State.GOING_BACK);
                    }
                } else {
                    Log.e(TAG, "Backend evaluation failed. Status: " + code);
                    transitionTo(State.GOING_BACK);
                }
            } catch (Exception e) {
                Log.e(TAG, "Network error evaluating job", e);
                transitionTo(State.GOING_BACK);
            }
        }).start();
    }

    private void takeScreenshotAndAnalyze() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            takeScreenshot(android.view.Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
                @Override
                public void onSuccess(ScreenshotResult screenshotResult) {
                    Log.d(TAG, "Screenshot taken successfully. Sending to Gemini...");
                    android.widget.Toast.makeText(NaukriAutomationService.this, "Sending screen to Gemini...", android.widget.Toast.LENGTH_SHORT).show();
                    
                    // Convert HardwareBuffer to Bitmap
                    android.hardware.HardwareBuffer hardwareBuffer = screenshotResult.getHardwareBuffer();
                    android.graphics.Bitmap bitmap = android.graphics.Bitmap.wrapHardwareBuffer(hardwareBuffer, screenshotResult.getColorSpace());
                    hardwareBuffer.close();

                    if (bitmap != null) {
                        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, baos);
                        byte[] imageBytes = baos.toByteArray();
                        String base64Image = android.util.Base64.encodeToString(imageBytes, android.util.Base64.NO_WRAP);
                        
                        sendToGeminiVision(base64Image);
                    }
                }

                @Override
                public void onFailure(int errorCode) {
                    Log.e(TAG, "Screenshot failed with error code: " + errorCode);
                    transitionTo(State.GOING_BACK);
                }
            });
        } else {
            Log.e(TAG, "Screenshot API requires Android 11+");
            transitionTo(State.GOING_BACK);
        }
    }

    private void sendToGeminiVision(String base64Image) {
        if (geminiApiKey == null || geminiApiKey.isEmpty()) {
            Log.e(TAG, "No Gemini API Key found!");
            transitionTo(State.GOING_BACK);
            return;
        }

        new Thread(() -> {
            try {
                java.net.URL url = new java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + geminiApiKey);
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                String jsonPayload = "{" +
                    "\"contents\": [{" +
                        "\"parts\": [{" +
                            "\"text\": \"Analyze this screen. It is a job application screen. Determine if I should apply for this job based on this profile: Tech Stack: " + targetTechStack + ", Experience: " + targetExperience + ". Return JSON with 'apply': true or false, and 'reason'.\"" +
                        "}, {" +
                            "\"inline_data\": {" +
                                "\"mime_type\": \"image/jpeg\"," +
                                "\"data\": \"" + base64Image + "\"" +
                            "}" +
                        "}]" +
                    "}]" +
                "}";

                try(java.io.OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonPayload.getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                int code = conn.getResponseCode();
                if (code == 200) {
                    java.io.InputStream is = conn.getInputStream();
                    java.util.Scanner scanner = new java.util.Scanner(is).useDelimiter("\\A");
                    String response = scanner.hasNext() ? scanner.next() : "";
                    Log.d(TAG, "Gemini Response: " + response);

                    if (response.contains("\"apply\": true") || response.contains("\"apply\":true") || response.toLowerCase().contains("true")) {
                        Log.d(TAG, "Gemini says APPLY!");
                        transitionTo(State.APPLYING);
                    } else {
                        Log.d(TAG, "Gemini says SKIP.");
                        transitionTo(State.GOING_BACK);
                    }
                } else {
                    Log.e(TAG, "Gemini evaluation failed. Status: " + code);
                    transitionTo(State.GOING_BACK);
                }
            } catch (Exception e) {
                Log.e(TAG, "Network error calling Gemini", e);
                transitionTo(State.GOING_BACK);
            }
        }).start();
    }
}
