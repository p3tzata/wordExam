package com.example.WordCFExam.utitliy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

public class SpeechToTextUtil {

    public interface Listener {
        void onListening();

        void onPartial(String text);

        void onResults(List<String> candidates);

        void onError(String message);
    }

    private final SpeechRecognizer recognizer;
    private final Intent intent;

    public static boolean isAvailable(Context context) {
        return SpeechRecognizer.isRecognitionAvailable(context);
    }

    public SpeechToTextUtil(Context context, String languageTag, Listener listener) {
        recognizer = SpeechRecognizer.createSpeechRecognizer(context);
        intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        // Silence timeouts in ms; some recognizers ignore these hints
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 8000L);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                listener.onListening();
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
                ArrayList<String> list = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (list != null && !list.isEmpty()) {
                    listener.onPartial(list.get(0));
                }
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> list = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (list == null || list.isEmpty()) {
                    listener.onError("Nothing recognized");
                } else {
                    listener.onResults(list);
                }
            }

            @Override
            public void onError(int error) {
                String msg;
                switch (error) {
                    case SpeechRecognizer.ERROR_NO_MATCH:
                    case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                        msg = "Nothing recognized, try again";
                        break;
                    case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                        msg = "Microphone permission missing";
                        break;
                    case SpeechRecognizer.ERROR_NETWORK:
                    case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                        msg = "Network error (language may need online recognition)";
                        break;
                    default:
                        msg = "Speech recognition error (" + error + ")";
                }
                listener.onError(msg);
            }

            @Override
            public void onBeginningOfSpeech() {
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
            }

            @Override
            public void onEvent(int eventType, Bundle params) {
            }
        });
    }

    public void startListening() {
        recognizer.startListening(intent);
    }

    public void destroy() {
        recognizer.destroy();
    }

    private static String normalize(String s) {
        String n = Normalizer.normalize(s.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^\\p{L}\\p{N} ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return n;
    }

    /** Returns 0..1 similarity based on Levenshtein distance, ignoring case, accents and punctuation. */
    public static double similarity(String a, String b) {
        a = normalize(a);
        b = normalize(b);
        int max = Math.max(a.length(), b.length());
        if (max == 0) {
            return 1;
        }
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] t = prev;
            prev = cur;
            cur = t;
        }
        return 1.0 - (double) prev[b.length()] / max;
    }

    public static int tokenCount(String text) {
        String n = normalize(text);
        return n.isEmpty() ? 0 : n.split(" ").length;
    }

    public static class Match {
        public final double score;
        public final String heard;

        Match(double score, String heard) {
            this.score = score;
            this.heard = heard;
        }
    }

    /** Finds the best fuzzy occurrence of word (one or more tokens) anywhere inside spoken text. */
    public static Match findWord(String spoken, String word) {
        String[] tokens = normalize(spoken).split(" ");
        int k = normalize(word).split(" ").length;
        double best = 0;
        String heard = "";
        for (int i = 0; i + k <= tokens.length; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = i; j < i + k; j++) {
                sb.append(j > i ? " " : "").append(tokens[j]);
            }
            double score = similarity(sb.toString(), word);
            if (score > best) {
                best = score;
                heard = sb.toString();
            }
        }
        return new Match(best, heard);
    }
}
