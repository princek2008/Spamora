package com.abps.spamora.ml;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Log;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MediaSpamScanner {

    private static final String TAG = "MediaSpamScanner";

    private static final String[] SPAM_KEYWORDS = {
            "prize", "winner", "reward", "lottery", "crypto", "bitcoin",
            "telegram", "giftcard", "freecash", "cash", "invoice", "receipt",
            "airdrop", "urgent", "suspicious", "scam", "earn", "profit",
            "bonus", "claim", "qr", "qrcode", "offer", "discount", "jackpot"
    };

    public static MediaScanResult scanImage(Context context, Uri uri) {
        String fileName = queryFileName(context, uri);
        long fileSizeBytes = queryFileSize(context, uri);
        String formattedSize = formatSize(fileSizeBytes);

        Bitmap fullBitmap = null;
        Bitmap thumbnail = null;
        int width = 0;
        int height = 0;

        try {
            // First decode bounds
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            InputStream is = context.getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(is, null, options);
            if (is != null) is.close();

            width = options.outWidth;
            height = options.outHeight;

            // Compute safe inSampleSize for analysis (max ~600px)
            int sampleSize = 1;
            int maxDim = Math.max(width, height);
            while (maxDim / sampleSize > 600) {
                sampleSize *= 2;
            }

            options.inJustDecodeBounds = false;
            options.inSampleSize = sampleSize;
            options.inPreferredConfig = Bitmap.Config.RGB_565;

            is = context.getContentResolver().openInputStream(uri);
            fullBitmap = BitmapFactory.decodeStream(is, null, options);
            if (is != null) is.close();

            if (fullBitmap != null) {
                int thumbW = 320;
                int thumbH = (int) ((float) fullBitmap.getHeight() / fullBitmap.getWidth() * thumbW);
                if (thumbH <= 0) thumbH = 320;
                thumbnail = Bitmap.createScaledBitmap(fullBitmap, thumbW, Math.min(thumbH, 320), true);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error decoding image uri", e);
        }

        String resolution = (width > 0 && height > 0) ? width + " x " + height : "Unknown";

        // Analysis
        List<String> riskFactors = new ArrayList<>();
        double score = 10.0; // Base baseline

        // 1. Keyword check in filename
        String lowerName = (fileName != null ? fileName : "").toLowerCase(Locale.ROOT);
        boolean nameMatch = false;
        for (String kw : SPAM_KEYWORDS) {
            if (lowerName.contains(kw)) {
                nameMatch = true;
                break;
            }
        }
        if (nameMatch) {
            score += 35.0;
            riskFactors.add("Promotional/Scam keyword detected in file name");
        }

        // 2. Aspect Ratio & Dimensions
        if (width > 0 && height > 0) {
            float ratio = (float) height / width;
            if (ratio >= 1.7f && ratio <= 2.3f) {
                score += 15.0;
                riskFactors.add("Screenshot / Mobile message capture format (~19:9 ratio)");
            } else if (Math.abs(ratio - 1.0f) < 0.08f) {
                score += 12.0;
                riskFactors.add("Square promotional flyer / social media ad format (1:1)");
            } else if (ratio >= 1.2f && ratio <= 1.4f) {
                score += 10.0;
                riskFactors.add("Standard marketing poster / document format (4:5)");
            }
        }

        // 3. Visual Content Analysis (Luminance Transitions & Color Saturation)
        if (fullBitmap != null) {
            int bmW = fullBitmap.getWidth();
            int bmH = fullBitmap.getHeight();

            int textEdgeTransitions = 0;
            int alertColorPixels = 0;
            int totalSampled = 0;

            int stepX = Math.max(1, bmW / 50);
            int stepY = Math.max(1, bmH / 50);

            float[] hsv = new float[3];
            int prevLuminance = -1;

            for (int y = 0; y < bmH; y += stepY) {
                prevLuminance = -1;
                for (int x = 0; x < bmW; x += stepX) {
                    totalSampled++;
                    int pixel = fullBitmap.getPixel(x, y);

                    int r = Color.red(pixel);
                    int g = Color.green(pixel);
                    int b = Color.blue(pixel);
                    int lum = (int) (0.299 * r + 0.587 * g + 0.114 * b);

                    // Check sharp contrast change (text on flyer)
                    if (prevLuminance != -1 && Math.abs(lum - prevLuminance) > 65) {
                        textEdgeTransitions++;
                    }
                    prevLuminance = lum;

                    // Check high-urgency promotional color (saturated Red, Neon Yellow, Alert Amber)
                    Color.colorToHSV(pixel, hsv);
                    float hue = hsv[0];
                    float sat = hsv[1];
                    float val = hsv[2];

                    if (sat > 0.65f && val > 0.60f) {
                        if ((hue >= 0 && hue <= 25) || (hue >= 340 && hue <= 360)) {
                            // Alert Red
                            alertColorPixels++;
                        } else if (hue >= 45 && hue <= 65) {
                            // Bright Warning Yellow
                            alertColorPixels++;
                        }
                    }
                }
            }

            if (totalSampled > 0) {
                float edgeRate = (float) textEdgeTransitions / totalSampled;
                float alertRate = (float) alertColorPixels / totalSampled;

                if (edgeRate > 0.16f) {
                    score += 25.0;
                    riskFactors.add("High-density text overlay / digital poster graphics detected");
                }
                if (alertRate > 0.15f) {
                    score += 20.0;
                    riskFactors.add("Urgency alert color palette (intense red/yellow graphics)");
                }

                // Natural camera photo detection
                if (edgeRate < 0.08f && alertRate < 0.05f && !nameMatch) {
                    score -= 20.0;
                    riskFactors.add("Natural photographic gradients and continuous tones");
                }
            }
        }

        int spamProbability = (int) Math.round(Math.min(98.0, Math.max(2.0, score)));
        boolean isSpam = spamProbability >= 50;

        String riskLevel;
        String advice;

        if (spamProbability >= 75) {
            riskLevel = "HIGH RISK SPAM";
            advice = "This image exhibits typical traits of a spam banner, fake lottery, or phishing flyer. Do not scan QR codes, visit printed URLs, or contact numbers shown in this image.";
        } else if (spamProbability >= 45) {
            riskLevel = "SUSPICIOUS";
            advice = "Visual characteristics indicate a promotional graphic or message screenshot. Verify the source before trusting any offers or claims.";
        } else if (spamProbability >= 20) {
            riskLevel = "LOW RISK";
            advice = "Minor graphic features detected, but no dominant spam patterns found.";
        } else {
            riskLevel = "SAFE";
            advice = "No spam flyers, phishing layouts, or malicious promotional markers detected.";
        }

        return new MediaScanResult(
                "Photo",
                fileName != null ? fileName : "image.jpg",
                resolution,
                formattedSize,
                "",
                spamProbability,
                riskLevel,
                isSpam,
                riskFactors,
                advice,
                thumbnail
        );
    }

    public static MediaScanResult scanVideo(Context context, Uri uri) {
        String fileName = queryFileName(context, uri);
        long fileSizeBytes = queryFileSize(context, uri);
        String formattedSize = formatSize(fileSizeBytes);

        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        int width = 0;
        int height = 0;
        long durationMs = 0;
        int bitrate = 0;
        String title = "";
        Bitmap keyframe = null;

        try {
            retriever.setDataSource(context, uri);

            String widthStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
            String heightStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
            String durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            String bitStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);

            if (widthStr != null) width = Integer.parseInt(widthStr);
            if (heightStr != null) height = Integer.parseInt(heightStr);
            if (durStr != null) durationMs = Long.parseLong(durStr);
            if (bitStr != null) bitrate = Integer.parseInt(bitStr);

            // Extract keyframe at 1.0 second
            long targetTimeUs = Math.min(1000000L, durationMs * 500L);
            Bitmap rawFrame = retriever.getFrameAtTime(targetTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);

            if (rawFrame != null) {
                int thumbW = 320;
                int thumbH = (int) ((float) rawFrame.getHeight() / rawFrame.getWidth() * thumbW);
                if (thumbH <= 0) thumbH = 320;
                keyframe = Bitmap.createScaledBitmap(rawFrame, thumbW, Math.min(thumbH, 320), true);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error retrieving video metadata", e);
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {}
        }

        String resolution = (width > 0 && height > 0) ? width + " x " + height : "Unknown";
        int durationSec = (int) (durationMs / 1000);
        String formattedDuration = durationSec > 0 ? durationSec + "s" : "< 1s";

        // Analysis
        List<String> riskFactors = new ArrayList<>();
        double score = 10.0;

        // 1. Keyword check in filename & title
        String lowerTarget = ((fileName != null ? fileName : "") + " " + (title != null ? title : "")).toLowerCase(Locale.ROOT);
        boolean nameMatch = false;
        for (String kw : SPAM_KEYWORDS) {
            if (lowerTarget.contains(kw)) {
                nameMatch = true;
                break;
            }
        }
        if (nameMatch) {
            score += 35.0;
            riskFactors.add("Promotional/Scam keyword detected in video title/name");
        }

        // 2. Short Viral Video Format
        if (durationSec >= 3 && durationSec <= 25) {
            score += 20.0;
            riskFactors.add("Short viral promotional clip duration (" + durationSec + " seconds)");
        }

        // 3. Vertical Aspect Ratio (Reels/TikTok/WhatsApp forward scheme)
        if (width > 0 && height > 0) {
            float ratio = (float) height / width;
            if (ratio >= 1.6f) {
                score += 15.0;
                riskFactors.add("Vertical aspect ratio typical of viral video ads (9:16)");
            }
        }

        // 4. Keyframe Visual Analysis
        if (keyframe != null) {
            int bmW = keyframe.getWidth();
            int bmH = keyframe.getHeight();
            int textTransitions = 0;
            int total = 0;

            int stepX = Math.max(1, bmW / 40);
            int stepY = Math.max(1, bmH / 40);

            for (int y = 0; y < bmH; y += stepY) {
                int prevLum = -1;
                for (int x = 0; x < bmW; x += stepX) {
                    total++;
                    int p = keyframe.getPixel(x, y);
                    int lum = (int) (0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p));
                    if (prevLum != -1 && Math.abs(lum - prevLum) > 60) {
                        textTransitions++;
                    }
                    prevLum = lum;
                }
            }

            if (total > 0 && (float) textTransitions / total > 0.15f) {
                score += 20.0;
                riskFactors.add("Keyframe contains bold promotional text / caption overlays");
            }
        }

        // 5. Heavy compression artifact profile
        if (bitrate > 0 && bitrate < 400000 && width >= 720) {
            score += 15.0;
            riskFactors.add("Extreme video compression profile (typical multi-forward viral artifact)");
        }

        if (riskFactors.isEmpty()) {
            riskFactors.add("Standard video metadata with normal camera capture attributes");
        }

        int spamProbability = (int) Math.round(Math.min(98.0, Math.max(2.0, score)));
        boolean isSpam = spamProbability >= 50;

        String riskLevel;
        String advice;

        if (spamProbability >= 75) {
            riskLevel = "HIGH RISK SPAM";
            advice = "High probability of promotional spam, viral scam video, or unauthorized broadcast. Do not follow links, investment advice, or contact details in this video.";
        } else if (spamProbability >= 45) {
            riskLevel = "SUSPICIOUS";
            advice = "Video shows signs of viral marketing or promotional distribution. Be cautious before sharing.";
        } else if (spamProbability >= 20) {
            riskLevel = "LOW RISK";
            advice = "Minor marketing indicators present, but no severe threat found.";
        } else {
            riskLevel = "SAFE";
            advice = "No suspicious promotional spam or viral scam patterns detected in video frames.";
        }

        return new MediaScanResult(
                "Video",
                fileName != null ? fileName : "video.mp4",
                resolution,
                formattedSize,
                formattedDuration,
                spamProbability,
                riskLevel,
                isSpam,
                riskFactors,
                advice,
                keyframe
        );
    }

    private static String queryFileName(Context context, Uri uri) {
        String result = null;
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) {
                        result = cursor.getString(index);
                    }
                }
            } catch (Exception ignored) {}
        }
        if (result == null) {
            result = uri.getLastPathSegment();
        }
        return result != null ? result : "media_file";
    }

    private static long queryFileSize(Context context, Uri uri) {
        long size = 0;
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.SIZE);
                    if (index >= 0) {
                        size = cursor.getLong(index);
                    }
                }
            } catch (Exception ignored) {}
        }
        return size;
    }

    private static String formatSize(long bytes) {
        if (bytes <= 0) return "Unknown size";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
