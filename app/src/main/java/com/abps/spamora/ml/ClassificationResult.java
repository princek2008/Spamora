package com.abps.spamora.ml;

import java.util.Collections;
import java.util.List;

public class ClassificationResult {

    private final boolean isSpam;
    private final double spamProbability;
    private final int confidencePercent;
    private final String riskLevel;
    private final List<String> topKeywords;
    private final String explanation;

    public ClassificationResult(
            boolean isSpam,
            double spamProbability,
            int confidencePercent,
            String riskLevel,
            List<String> topKeywords,
            String explanation) {
        this.isSpam = isSpam;
        this.spamProbability = spamProbability;
        this.confidencePercent = confidencePercent;
        this.riskLevel = riskLevel;
        this.topKeywords = topKeywords != null ? topKeywords : Collections.emptyList();
        this.explanation = explanation;
    }

    public boolean isSpam() {
        return isSpam;
    }

    public double getSpamProbability() {
        return spamProbability;
    }

    public int getConfidencePercent() {
        return confidencePercent;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public List<String> getTopKeywords() {
        return topKeywords;
    }

    public String getExplanation() {
        return explanation;
    }
}
