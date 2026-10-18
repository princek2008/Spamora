package com.abps.spamora;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class DetectionActivity extends AppCompatActivity {

    private EditText messageInput;
    private TextView resultTitle;
    private TextView resultText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_detection);

        messageInput = findViewById(R.id.messageInput);
        resultTitle = findViewById(R.id.resultTitle);
        resultText = findViewById(R.id.resultText);

        Button checkButton = findViewById(R.id.checkButton);

        checkButton.setOnClickListener(view -> {

            String message = messageInput.getText()
                    .toString()
                    .trim();

            if (message.isEmpty()) {
                resultTitle.setText("Message Required");
                resultText.setText(
                        "Please enter a message to analyze."
                );
                return;
            }

            analyzeMessage(message);
        });
    }

    private void analyzeMessage(String message) {

        String text = message.toLowerCase(Locale.ROOT);

        String[] suspiciousPatterns = {
                "you have won",
                "claim your prize",
                "claim your reward",
                "free cash",
                "click here immediately",
                "send your password",
                "share your otp",
                "urgent action required",
                "limited time offer"
        };

        int matches = 0;

        for (String pattern : suspiciousPatterns) {
            if (text.contains(pattern)) {
                matches++;
            }
        }

        if (matches > 0) {

            resultTitle.setText("⚠ Possible Spam");

            resultText.setText(
                    "Found " + matches
                            + " suspicious text pattern(s).\n\n"
                            + "Be careful before clicking links "
                            + "or sharing personal information."
            );

        } else {

            resultTitle.setText("No Known Spam Pattern");

            resultText.setText(
                    "No suspicious pattern was found "
                            + "by the current rules.\n\n"
                            + "This does not guarantee that "
                            + "the message is safe."
            );
        }
    }
}