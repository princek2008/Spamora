package com.abps.spamora;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.abps.spamora.ml.ClassificationResult;
import com.abps.spamora.ml.MediaScanResult;
import com.abps.spamora.ml.MediaSpamScanner;
import com.abps.spamora.ml.SpamClassifier;

import java.util.ArrayList;

public class DashboardActivity extends Activity {

    private FrameLayout content;
    private TextView[] navItems;

    private final int navy = Color.rgb(2, 18, 44);
    private final int cyan = Color.rgb(34, 211, 238);
    private final int white = Color.WHITE;
    private final int muted = Color.rgb(170, 184, 208);
    private final int inputText = Color.rgb(23, 32, 51);

    private final ArrayList<String> history = new ArrayList<>();

    private EditText messageField;
    private EditText subjectField;
    private EditText emailField;
    private TextView mediaResult;
    private ImageView mediaThumbnail;
    private SpamClassifier classifier;

    private static final int PICK_PHOTO = 100;
    private static final int PICK_VIDEO = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        classifier = SpamClassifier.getInstance(this);

        content = findViewById(R.id.dashboardContent);

        navItems = new TextView[] {
                findViewById(R.id.navMessages),
                findViewById(R.id.navEmail),
                findViewById(R.id.navMedia),
                findViewById(R.id.navProfile)
        };

        findViewById(R.id.historyButton).setOnClickListener(
                v -> showHistory()
        );

        navItems[0].setOnClickListener(v -> showTab(0));
        navItems[1].setOnClickListener(v -> showTab(1));
        navItems[2].setOnClickListener(v -> showTab(2));
        navItems[3].setOnClickListener(v -> showTab(3));

        showTab(0);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(8), dp(16), dp(16));
        return layout;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radiusDp));
        return bg;
    }

    private EditText input(String hint, int minHeightDp) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setTextColor(inputText);
        field.setHintTextColor(Color.rgb(102, 112, 133));
        field.setTextSize(16);
        field.setPadding(dp(16), dp(14), dp(16), dp(14));
        field.setBackground(rounded(white, 16));
        field.setGravity(Gravity.TOP | Gravity.START);
        field.setMinHeight(dp(minHeightDp));
        return field;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(navy);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTypeface(null, Typeface.BOLD);
        b.setBackground(rounded(cyan, 26));
        return b;
    }

    private ImageView createAvatar() {
        ImageView avatar = new ImageView(this);
        avatar.setImageResource(R.drawable.hero_girl);
        avatar.setScaleType(ImageView.ScaleType.FIT_CENTER);

        return avatar;
    }

    private void showTab(int tab) {
        content.removeAllViews();

        for (int i = 0; i < navItems.length; i++) {
            int color = i == tab ? cyan : muted;
            navItems[i].setTextColor(color);
            navItems[i].setTypeface(
                    null, i == tab ? Typeface.BOLD : Typeface.NORMAL
            );
            navItems[i].setCompoundDrawableTintList(
                    android.content.res.ColorStateList.valueOf(color)
            );
            android.graphics.drawable.Drawable[] drawables = navItems[i].getCompoundDrawables();
            for (android.graphics.drawable.Drawable d : drawables) {
                if (d != null) {
                    d.mutate();
                    d.setTint(color);
                }
            }
        }

        if (tab == 0) {
            showMessages();
        } else if (tab == 1) {
            showEmail();
        } else if (tab == 2) {
            showMedia();
        } else {
            showProfile();
        }
    }

    private void showMessages() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout page = column();

        ImageView avatar = createAvatar();
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(240)
        );
        ap.gravity = Gravity.CENTER_HORIZONTAL;
        ap.bottomMargin = dp(8);
        page.addView(avatar, ap);

        TextView heading = text("Message Protection", 24, white);
        heading.setTypeface(null, Typeface.BOLD);
        page.addView(heading);

        TextView description = text(
                "Paste a message to check it for suspicious patterns.",
                15, muted
        );
        LinearLayout.LayoutParams dpParam = params(-1, -2);
        dpParam.topMargin = dp(6);
        page.addView(description, dpParam);

        messageField = input("Paste your message here...", 130);
        messageField.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                        | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        );

        LinearLayout.LayoutParams ip = params(-1, dp(130));
        ip.topMargin = dp(18);
        page.addView(messageField, ip);

        Button analyze = button("Analyze Message");
        LinearLayout.LayoutParams bp = params(-1, dp(52));
        bp.topMargin = dp(16);
        page.addView(analyze, bp);

        TextView result = text(
                "Your analysis result will appear here.",
                15, muted
        );
        LinearLayout.LayoutParams rp = params(-1, -2);
        rp.topMargin = dp(20);
        page.addView(result, rp);

        analyze.setOnClickListener(v -> {
            String message = messageField.getText().toString().trim();

            if (message.isEmpty()) {
                messageField.setError("Enter a message first");
                return;
            }

            ClassificationResult cr = classifier.classify(message);

            StringBuilder resText = new StringBuilder();
            resText.append(cr.getRiskLevel())
                    .append(" • ")
                    .append(cr.getConfidencePercent())
                    .append("% Spam Probability\n\n")
                    .append(cr.getExplanation());

            if (!cr.getTopKeywords().isEmpty()) {
                resText.append("\n\nKey Risk Indicators Detected:\n• ")
                        .append(String.join("\n• ", cr.getTopKeywords()));
            }

            resText.append("\n\n(Analyzed locally on-device with Spamora AI model)");

            result.setTextColor(cr.isSpam() ? cyan : white);
            result.setText(resText.toString());

            history.add("Message: " + cr.getRiskLevel() + " (" + cr.getConfidencePercent() + "% AI)");
        });

        scrollView.addView(page);
        content.addView(scrollView);
    }

    private void showEmail() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout page = column();

        ImageView avatar = createAvatar();
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(240)
        );
        ap.gravity = Gravity.CENTER_HORIZONTAL;
        ap.bottomMargin = dp(8);
        page.addView(avatar, ap);

        TextView heading = text("Email Protection", 24, white);
        heading.setTypeface(null, Typeface.BOLD);
        page.addView(heading);

        TextView description = text(
                "Paste the subject and body of an email.",
                15, muted
        );
        LinearLayout.LayoutParams dpParam = params(-1, -2);
        dpParam.topMargin = dp(6);
        page.addView(description, dpParam);

        subjectField = input("Email subject", 50);
        LinearLayout.LayoutParams sp = params(-1, dp(50));
        sp.topMargin = dp(16);
        page.addView(subjectField, sp);

        emailField = input("Paste the email body here...", 130);
        emailField.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        );

        LinearLayout.LayoutParams ep = params(-1, dp(130));
        ep.topMargin = dp(12);
        page.addView(emailField, ep);

        Button analyze = button("Analyze Email");
        LinearLayout.LayoutParams bp = params(-1, dp(52));
        bp.topMargin = dp(16);
        page.addView(analyze, bp);

        TextView result = text(
                "Email analysis will appear here.",
                15, muted
        );
        LinearLayout.LayoutParams rp = params(-1, -2);
        rp.topMargin = dp(20);
        page.addView(result, rp);

        analyze.setOnClickListener(v -> {
            String subject = subjectField.getText().toString().trim();
            String body = emailField.getText().toString().trim();

            if (subject.isEmpty() && body.isEmpty()) {
                Toast.makeText(this,
                        "Enter an email subject or body",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            ClassificationResult cr = classifier.classifyEmail(subject, body);

            StringBuilder resText = new StringBuilder();
            resText.append(cr.getRiskLevel())
                    .append(" • ")
                    .append(cr.getConfidencePercent())
                    .append("% Spam Probability\n\n")
                    .append(cr.getExplanation());

            if (!cr.getTopKeywords().isEmpty()) {
                resText.append("\n\nKey Risk Indicators Detected:\n• ")
                        .append(String.join("\n• ", cr.getTopKeywords()));
            }

            resText.append("\n\n(Analyzed locally on-device with Spamora AI model)");

            result.setTextColor(cr.isSpam() ? cyan : white);
            result.setText(resText.toString());

            history.add("Email: " + cr.getRiskLevel() + " (" + cr.getConfidencePercent() + "% AI)");
        });

        scrollView.addView(page);
        content.addView(scrollView);
    }

    private void showMedia() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout page = column();

        ImageView avatar = createAvatar();
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(240)
        );
        ap.gravity = Gravity.CENTER_HORIZONTAL;
        ap.bottomMargin = dp(8);
        page.addView(avatar, ap);

        TextView heading = text("Media Protection", 24, white);
        heading.setTypeface(null, Typeface.BOLD);
        page.addView(heading);

        TextView description = text(
                "Choose a photo or video from your device.",
                15, muted
        );
        LinearLayout.LayoutParams dpParam = params(-1, -2);
        dpParam.topMargin = dp(6);
        page.addView(description, dpParam);

        Button photo = button("Upload Photo");
        LinearLayout.LayoutParams pp = params(-1, dp(52));
        pp.topMargin = dp(20);
        page.addView(photo, pp);

        Button video = button("Upload Video");
        LinearLayout.LayoutParams vp = params(-1, dp(52));
        vp.topMargin = dp(12);
        page.addView(video, vp);

        photo.setOnClickListener(v -> openMedia("image/*", PICK_PHOTO));
        video.setOnClickListener(v -> openMedia("video/*", PICK_VIDEO));

        mediaThumbnail = new ImageView(this);
        mediaThumbnail.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mediaThumbnail.setBackground(rounded(Color.rgb(16, 26, 48), 16));
        mediaThumbnail.setPadding(dp(4), dp(4), dp(4), dp(4));
        mediaThumbnail.setVisibility(View.GONE);
        LinearLayout.LayoutParams tp = params(-1, dp(180));
        tp.topMargin = dp(16);
        page.addView(mediaThumbnail, tp);

        mediaResult = text(
                "Select a photo or video above to scan its spam probability with on-device AI.",
                15, muted
        );
        LinearLayout.LayoutParams rp = params(-1, -2);
        rp.topMargin = dp(16);
        page.addView(mediaResult, rp);

        scrollView.addView(page);
        content.addView(scrollView);
    }

    private void openMedia(String type, int requestCode) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType(type);
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        try {
            startActivityForResult(intent, requestCode);
        } catch (Exception e) {
            try {
                Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                fallback.setType(type);
                startActivityForResult(Intent.createChooser(fallback, "Select Media"), requestCode);
            } catch (Exception ex) {
                Toast.makeText(this, "Unable to open file picker", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if ((requestCode == PICK_PHOTO || requestCode == PICK_VIDEO)
                && resultCode == RESULT_OK
                && data != null) {
            Uri uri = data.getData();

            if (uri != null) {
                boolean isVideo = (requestCode == PICK_VIDEO);

                if (mediaResult != null) {
                    mediaResult.setTextColor(cyan);
                    mediaResult.setText("Scanning " + (isVideo ? "video" : "photo") + " for spam probability with Spamora AI...");
                }

                new Thread(() -> {
                    MediaScanResult res;
                    if (isVideo) {
                        res = MediaSpamScanner.scanVideo(DashboardActivity.this, uri);
                    } else {
                        res = MediaSpamScanner.scanImage(DashboardActivity.this, uri);
                    }

                    runOnUiThread(() -> {
                        if (mediaThumbnail != null && res.getThumbnail() != null) {
                            mediaThumbnail.setImageBitmap(res.getThumbnail());
                            mediaThumbnail.setVisibility(View.VISIBLE);
                        }

                        StringBuilder sb = new StringBuilder();
                        sb.append(res.getRiskLevel())
                                .append(" • ")
                                .append(res.getSpamProbabilityPercent())
                                .append("% Spam Probability\n\n")
                                .append("Media: ").append(res.getMediaType())
                                .append(" (").append(res.getResolution());
                        if (!res.getDuration().isEmpty()) {
                            sb.append(", ").append(res.getDuration());
                        }
                        sb.append(", ").append(res.getFileSize()).append(")\n\n");
                        sb.append(res.getAdvice());

                        if (!res.getRiskFactors().isEmpty()) {
                            sb.append("\n\nDetected Risk Factors:\n• ")
                                    .append(String.join("\n• ", res.getRiskFactors()));
                        }

                        sb.append("\n\n(Analyzed locally on-device with Spamora AI model)");

                        if (mediaResult != null) {
                            mediaResult.setTextColor(res.isSpam() ? cyan : white);
                            mediaResult.setText(sb.toString());
                        }

                        history.add(res.getMediaType() + ": " + res.getRiskLevel()
                                + " (" + res.getSpamProbabilityPercent() + "% AI)");

                        Toast.makeText(DashboardActivity.this,
                                res.getMediaType() + " scan complete: " + res.getSpamProbabilityPercent() + "% Spam Probability",
                                Toast.LENGTH_SHORT).show();
                    });
                }).start();
            }
        }
    }

    private void showProfile() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout page = column();

        ImageView avatar = createAvatar();
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(240)
        );
        ap.gravity = Gravity.CENTER_HORIZONTAL;
        ap.bottomMargin = dp(8);
        page.addView(avatar, ap);

        TextView heading = text("About Spamora", 24, white);
        heading.setTypeface(null, Typeface.BOLD);
        page.addView(heading);

        TextView about = text(
                "🛡️ About Spamora\n\n"
                        + "Your Smart Shield Against Digital Threats\n\n"
                        + "Spamora is a digital safety application developed by the ABPS Team (Advanced Blocking and Protection System).\n\n"
                        + "In today's digital world, suspicious messages, fraudulent emails, and potentially harmful images and videos can pose risks to our privacy and security. We created Spamora with a vision to help people identify potentially suspicious content and make safer, more informed decisions online.\n\n"
                        + "Our goal is to bring multiple detection capabilities together in one convenient application, allowing users to analyze messages, emails, photos, and videos in one place. We aim to make digital safety simpler, smarter, and more accessible to everyone.\n\n"
                        + "✨ Our Features\n\n"
                        + "• Message Detection: Helps identify potentially suspicious messages, spam, and scam attempts.\n"
                        + "• Email Detection: Helps analyze emails for signs of spam and potential fraud.\n"
                        + "• Photo Analysis: Aims to identify potentially suspicious visual content.\n"
                        + "• Video Analysis: Aims to help identify potentially harmful or misleading video content.\n"
                        + "• Future Innovations: We plan to introduce more intelligent features and expand Spamora's capabilities through future updates.\n\n"
                        + "The availability and accuracy of these features depend on the current version of the application.\n\n"
                        + "👨‍💻 Meet Our Team\n\n"
                        + "Spamora is a collaborative project built by four individuals who share a passion for technology, creativity, and digital safety. Together, we are working to turn our ideas into practical solutions that can make a difference in the digital world.\n\n"
                        + "Our Team Members:\n"
                        + "• Ankit — Team Member\n"
                        + "• Prince — Team Member\n"
                        + "• Sandeep — Team Member\n"
                        + "• Bhumisha — Team Member\n\n"
                        + "Together, we believe in teamwork, continuous learning, and innovation. Spamora represents our shared effort to explore new technologies and develop smarter ways to recognize digital threats.\n\n"
                        + "🚀 Our Vision\n\n"
                        + "At ABPS, we believe that digital safety should be accessible to everyone. Spamora is just the beginning of our journey.\n\n"
                        + "We aim to continuously improve the application, introduce new detection capabilities, and develop useful features that help people navigate the digital world with greater confidence.\n\n"
                        + "Our Mission:\n"
                        + "Detect threats. Strengthen protection. Build a safer digital future.\n\n"
                        + "🏢 Developed By\n\n"
                        + "ABPS Team\n"
                        + "Advanced Blocking and Protection System\n\n"
                        + "Spamora is a project created through the combined efforts, ideas, and dedication of our team.\n\n"
                        + "© Copyright Notice\n\n"
                        + "© 2026 ABPS Team — Advanced Blocking and Protection System. All rights reserved.\n\n"
                        + "Spamora's original design, branding, and project content are associated with the ABPS Team. Unauthorized reproduction or redistribution of original project materials without permission from the relevant rights holder is not permitted.\n\n"
                        + "Spamora is designed to assist users in identifying potentially suspicious content. Detection results are not a guarantee that content is safe or malicious.\n\n"
                        + "---\n\n"
                        + "💙 Our Signature\n\n"
                        + "SPAMORA\n"
                        + "Your Smart Shield Against Digital Threats.\n\n"
                        + "Developed with ❤️ by the ABPS Team\n"
                        + "Advanced Blocking and Protection System\n\n"
                        + "© 2026 ABPS Team. All rights reserved.",
                15, muted
        );

        LinearLayout.LayoutParams apParam = params(-1, -2);
        apParam.topMargin = dp(8);
        page.addView(about, apParam);

        scrollView.addView(page);
        content.addView(scrollView);
    }

    private void showHistory() {
        StringBuilder output = new StringBuilder();

        if (history.isEmpty()) {
            output.append("No analysis history yet.\n\nChecks you perform during this session will appear here.");
        } else {
            for (int i = history.size() - 1; i >= 0; i--) {
                output.append("• ")
                        .append(history.get(i))
                        .append("\n\n");
            }
            output.append("(Note: History is stored in memory for this session and is reset when the app closes.)");
        }

        new AlertDialog.Builder(this)
                .setTitle("Spamora History")
                .setMessage(output.toString())
                .setPositiveButton("Close", null)
                .setNegativeButton("Clear History", (dialog, which) -> {
                    history.clear();
                    Toast.makeText(this,
                            "History cleared",
                            Toast.LENGTH_SHORT).show();
                })
                .show();
    }
}
