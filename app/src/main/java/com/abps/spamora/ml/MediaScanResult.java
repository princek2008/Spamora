package com.abps.spamora.ml;

import android.graphics.Bitmap;

import java.util.Collections;
import java.util.List;

public class MediaScanResult {

    private final String mediaType; // "Photo" or "Video"
    private final String fileName;
    private final String resolution;
    private final String fileSize;
    private final String duration; // empty for photo
    private final int spamProbabilityPercent;
    private final String riskLevel; // "HIGH RISK SPAM", "SUSPICIOUS", "LOW RISK", "SAFE"
    private final boolean isSpam;
    private final List<String> riskFactors;
    private final String advice;
    private final Bitmap thumbnail;

    public MediaScanResult(
            String mediaType,
            String fileName,
            String resolution,
            String fileSize,
            String duration,
            int spamProbabilityPercent,
            String riskLevel,
            boolean isSpam,
            List<String> riskFactors,
            String advice,
            Bitmap thumbnail) {
        this.mediaType = mediaType;
        this.fileName = fileName;
        this.resolution = resolution;
        this.fileSize = fileSize;
        this.duration = duration != null ? duration : "";
        this.spamProbabilityPercent = spamProbabilityPercent;
        this.riskLevel = riskLevel;
        this.isSpam = isSpam;
        this.riskFactors = riskFactors != null ? riskFactors : Collections.emptyList();
        this.advice = advice;
        this.thumbnail = thumbnail;
    }

    public String getMediaType() {
        return mediaType;
    }

    public String getFileName() {
        return fileName;
    }

    public String getResolution() {
        return resolution;
    }

    public String getFileSize() {
        return fileSize;
    }

    public String getDuration() {
        return duration;
    }

    public int getSpamProbabilityPercent() {
        return spamProbabilityPercent;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public boolean isSpam() {
        return isSpam;
    }

    public List<String> getRiskFactors() {
        return riskFactors;
    }

    public String getAdvice() {
        return advice;
    }

    public Bitmap getThumbnail() {
        return thumbnail;
    }
}
