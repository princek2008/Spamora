package com.abps.spamora.ml;

import android.content.Context;
import android.util.Log;

import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

public class SpamClassifier {

    private static final String TAG = "SpamClassifier";
    private static final String MODEL_FILE = "spam_classifier_model.json";

    private static volatile SpamClassifier instance;

    private double logPriorSpam = -0.693147;
    private double logPriorHam = -0.693147;
    private double defaultLogProbSpam = -7.5;
    private double defaultLogProbHam = -7.5;

    // Feature -> {s: logProbSpam, h: logProbHam}
    private final Map<String, double[]> featureWeights = new HashMap<>();

    private static final Pattern URL_PATTERN = Pattern.compile("https?://\\S+|www\\.\\S+|bit\\.ly/\\S+|tinyurl\\.com/\\S+");
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\b\\+?[0-9]{10,12}\\b");
    private static final Pattern MONEY_PATTERN = Pattern.compile("[$₹£€]\\s*[0-9]+|[0-9]+\\s*(dollars|rupees|usd|inr|cash|pounds)");
    private static final Pattern PERCENT_PATTERN = Pattern.compile("[0-9]+\\s*%");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9_]");

    private boolean isLoaded = false;

    private SpamClassifier(Context context) {
        loadModel(context.getApplicationContext());
    }

    public static SpamClassifier getInstance(Context context) {
        if (instance == null) {
            synchronized (SpamClassifier.class) {
                if (instance == null) {
                    instance = new SpamClassifier(context);
                }
            }
        }
        return instance;
    }

    private synchronized void loadModel(Context context) {
        try {
            InputStream is = context.getAssets().open(MODEL_FILE);
            int size = is.available();
            byte[] buffer = new byte[size];
            int read = is.read(buffer);
            is.close();

            String jsonStr = new String(buffer, 0, read, StandardCharsets.UTF_8);
            JSONObject json = new JSONObject(jsonStr);

            logPriorSpam = json.optDouble("logPriorSpam", -0.7);
            logPriorHam = json.optDouble("logPriorHam", -0.7);
            defaultLogProbSpam = json.optDouble("defaultLogProbSpam", -7.5);
            defaultLogProbHam = json.optDouble("defaultLogProbHam", -7.5);

            JSONObject featuresObj = json.getJSONObject("features");
            Iterator<String> keys = featuresObj.keys();

            featureWeights.clear();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject weight = featuresObj.getJSONObject(key);
                double s = weight.getDouble("s");
                double h = weight.getDouble("h");
                featureWeights.put(key, new double[]{s, h});
            }

            isLoaded = true;
            Log.d(TAG, "Trained AI model loaded successfully with " + featureWeights.size() + " features.");
        } catch (Exception e) {
            Log.e(TAG, "Error loading AI model from assets", e);
            isLoaded = false;
        }
    }

    public List<String> extractFeatures(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            return tokens;
        }

        String lower = text.toLowerCase(Locale.ROOT);

        if (URL_PATTERN.matcher(lower).find()) {
            tokens.add("__url__");
        }
        if (PHONE_PATTERN.matcher(lower).find()) {
            tokens.add("__phone__");
        }
        if (MONEY_PATTERN.matcher(lower).find()) {
            tokens.add("__money__");
        }
        if (PERCENT_PATTERN.matcher(lower).find()) {
            tokens.add("__percent__");
        }

        String clean = URL_PATTERN.matcher(lower).replaceAll(" ");
        clean = NON_ALPHANUMERIC.matcher(clean).replaceAll(" ");

        String[] words = clean.trim().split("\\s+");
        List<String> filteredWords = new ArrayList<>();

        for (String w : words) {
            if (w.length() >= 2 && w.length() <= 20) {
                tokens.add(w);
                filteredWords.add(w);
            }
        }

        for (int i = 0; i < filteredWords.size() - 1; i++) {
            String bigram = filteredWords.get(i) + "_" + filteredWords.get(i + 1);
            tokens.add(bigram);
        }

        return tokens;
    }

    public ClassificationResult classify(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new ClassificationResult(
                    false,
                    0.0,
                    0,
                    "EMPTY",
                    Collections.emptyList(),
                    "No text provided for analysis."
            );
        }

        List<String> features = extractFeatures(text);

        double spamScore = logPriorSpam;
        double hamScore = logPriorHam;

        // Track feature contributions (log-odds ratio: s - h)
        List<Map.Entry<String, Double>> riskTokens = new ArrayList<>();

        for (String f : features) {
            double s;
            double h;
            if (featureWeights.containsKey(f)) {
                double[] w = featureWeights.get(f);
                s = w[0];
                h = w[1];
            } else {
                s = defaultLogProbSpam;
                h = defaultLogProbHam;
            }

            spamScore += s;
            hamScore += h;

            double diff = s - h;
            if (diff > 0.3) {
                riskTokens.add(new AbstractMap.SimpleEntry<>(f, diff));
            }
        }

        // Sort descending by risk contribution
        Collections.sort(riskTokens, (a, b) -> Double.compare(b.getValue(), a.getValue()));

        List<String> topKeywords = new ArrayList<>();
        for (int i = 0; i < Math.min(riskTokens.size(), 4); i++) {
            String cleanName = riskTokens.get(i).getKey().replace("_", " ");
            if (cleanName.startsWith("__") && cleanName.endsWith("__")) {
                cleanName = cleanName.substring(2, cleanName.length() - 2).toUpperCase(Locale.ROOT) + " DETECTED";
            }
            if (!topKeywords.contains(cleanName)) {
                topKeywords.add(cleanName);
            }
        }

        // Softmax probability calculation
        double maxScore = Math.max(spamScore, hamScore);
        double expSpam = Math.exp(spamScore - maxScore);
        double expHam = Math.exp(hamScore - maxScore);
        double probSpam = expSpam / (expSpam + expHam);

        int confidence = (int) Math.round(probSpam * 100);
        boolean isSpam = probSpam >= 0.50;

        String riskLevel;
        String explanation;

        if (confidence >= 80) {
            riskLevel = "HIGH RISK SPAM";
            explanation = "High confidence spam/phishing patterns detected by on-device AI. Avoid clicking links, sending money, or sharing credentials/OTPs.";
        } else if (confidence >= 50) {
            riskLevel = "SUSPICIOUS";
            explanation = "Several suspicious text patterns detected. Exercise caution and verify the sender before responding.";
        } else if (confidence >= 20) {
            riskLevel = "LOW RISK";
            explanation = "Minor trigger words found, but the overall message appears mostly normal. Stay alert.";
        } else {
            riskLevel = "SAFE";
            explanation = "No significant spam or phishing indicators detected by on-device AI.";
        }

        return new ClassificationResult(
                isSpam,
                probSpam,
                confidence,
                riskLevel,
                topKeywords,
                explanation
        );
    }

    public ClassificationResult classifyEmail(String subject, String body) {
        String combined = (subject != null ? subject : "") + " " + (body != null ? body : "");
        return classify(combined.trim());
    }

    public boolean isLoaded() {
        return isLoaded;
    }
}
