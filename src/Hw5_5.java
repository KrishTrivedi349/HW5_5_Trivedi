/*
Go to Google Cloud Console: Open: https://console.cloud.google.com
Click “APIs & Services”
Click “Library”
Search for: Cloud Translation API
Click on Enable
Create Credentials → API Key
Save the API Key to paste into the program
*/

import java.io.*;                  // For input/output streams
import java.net.HttpURLConnection; // For HTTP connection handling
import java.net.URL;               // For URL object
import java.util.Scanner;          // For user input

public class Hw5_5{

    private static final double[] ARABIC_FREQUENCIES = {
            11.6, // ا (Alif)
            4.8, // ب
            3.7, // ت
            1.1, // ث
            2.8, // ج
            2.6, // ح
            1.1, // خ
            3.5, // د
            1.0, // ذ
            4.7, // ر
            0.9, // ز
            6.5, // س
            3.0, // ش
            2.9, // ص
            1.5, // ض
            1.7, // ط
            0.7, // ظ
            3.9, // ع
            1.0, // غ
            3.0, // ف
            2.7, // ق
            3.6, // ك
            5.3, // ل
            3.1, // م
            7.2, // ن
            2.5, // ه
            6.0, // و
            6.7 // ي
    };

    private static final char[] ARABIC_ALPHABET = {
            'ا','ب','ت','ث','ج','ح','خ','د','ذ','ر',
            'ز','س','ش','ص','ض','ط','ظ','ع','غ','ف',
            'ق','ك','ل','م','ن','ه','و','ي'
    };

    public static void main(String[] args) throws Exception {

        // Create Scanner to read user input from keyboard
        Scanner sc = new Scanner(System.in);

        // Prompt user for Google API key
        System.out.print("Enter the API Key: ");
        String apiKey = sc.nextLine();

        // Prompt user for text to translate
        System.out.print("Enter the plaintext: ");
        String text = sc.nextLine();

        // Prompt user Cipher key shift
        System.out.print("Enter Caesar Cipher key: ");
        int keyShift = sc.nextInt();


        // Build the request URL with API key
        String urlStr = "https://translation.googleapis.com/language/translate/v2"
                + "?key=" + apiKey;

        // Create URL object
        URL url = new URL(urlStr);

        // Open HTTP connection to the API endpoint
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        // Set request method to POST (required by API)
        conn.setRequestMethod("POST");

        // Enable sending data in request body
        conn.setDoOutput(true);

        // Set content type to JSON
        conn.setRequestProperty("Content-Type", "application/json");

        // Create JSON request body
        // q = text to translate
        // target = target language (ar = Arabic)
        String jsonInput = "{ \"q\": \"" + text + "\", \"target\": \"ar\" }";

        // Send JSON data to API
        try (OutputStream os = conn.getOutputStream()) {
            // Convert string to bytes using UTF-8 encoding
            os.write(jsonInput.getBytes("utf-8"));
        }

        // Read response from API (input stream)
        BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), "utf-8"));

        // Store response text
        StringBuilder response = new StringBuilder();
        String line;

        // Read response line by line
        while ((line = br.readLine()) != null) {
            response.append(line.trim());
        }

        // Output full JSON response
        System.out.println(response.toString());

        // NOTE:
        // Response will look like:
        // {
        //   "data": {
        //     "translations": [
        //       { "translatedText": "..." }
        //     ]
        //   }
        // }

        // Extract just the translated text from the JSON response
        String translatedText = extractTranslatedText(response.toString());
        System.out.println("Translated text: " + translatedText);


        // Example Caesar cipher text (shifted version of a known sentence)
        //String ciphertext = "Qr cqrb rb tarbq";


        String ciphertext = decryptEncryptArabic(translatedText, -keyShift);
        System.out.println("Encrypted text: " + ciphertext);


        // Attempt to decrypt using frequency analysis
        String bestGuess = decryptUsingFrequencyAnalysis(ciphertext);

        // Output the most likely plaintext
        System.out.println("Decrypted text (best guess): " + bestGuess);
    }

    /**
     * Pulls the value of "translatedText" out of the API's JSON response.
     */
    public static String extractTranslatedText(String json) {
        String key = "\"translatedText\": \"";
        int start = json.indexOf(key) + key.length();
        int end   = json.indexOf("\"", start);
        return json.substring(start, end);
    }
    /**
     * Tries all possible Caesar shifts and selects the one that produces
     * text closest to standard English letter frequencies.
     */
    public static String decryptUsingFrequencyAnalysis(String ciphertext) {
        String bestDecryption = "";
        double lowestChiSquare = Double.MAX_VALUE; // Lower is better match

        // Try all possible shifts (0–25)
        for (int shift = 0; shift < ARABIC_ALPHABET.length; shift++) {

            // Decrypt using the current shift
            String decryptedText = decryptEncryptArabic(ciphertext, shift);

            // Measure how "English-like" the result is
            double chiSquare = calculateChiSquare(decryptedText);

            // Keep track of the best (lowest chi-square score)
            if (chiSquare < lowestChiSquare) {
                lowestChiSquare = chiSquare;
                bestDecryption = decryptedText;
            }
        }

        return bestDecryption;
    }

    /**
     * Decrypts the Arabic Caesar cipher
     * Handles both uppercase and lowercase letters.
     */
    public static String decryptEncryptArabic(String text, int shift) {
        StringBuilder decryptEncryptText = new StringBuilder();

        for (char c : text.toCharArray()) {

            int index = -1;
            for (int i = 0; i < ARABIC_FREQUENCIES.length; i++) {
                if (c == ARABIC_ALPHABET[i]) {
                    index = i;
                    break;
                }
            }
            if (index != -1) {
                int newIndex = (index - shift + ARABIC_ALPHABET.length) % ARABIC_ALPHABET.length;
                decryptEncryptText.append(ARABIC_ALPHABET[newIndex]);
            } else {
                decryptEncryptText.append(c);

            }
        }
        return decryptEncryptText.toString();
    }

    /**
     * Computes the Chi-Square statistic:
     * Measures how closely the letter frequency of the given text
     * matches expected English letter frequencies.
     *
     * Lower value = closer match to English = more likely correct decryption
     */
    public static double calculateChiSquare(String text) {

        int[] letterCounts = new int[ARABIC_ALPHABET.length];
        int totalLetters = 0;

        // Count occurrences of each letter
        for (char c : text.toCharArray()) {

            for(int i = 0; i<ARABIC_FREQUENCIES.length; i++) {
                if(c == ARABIC_ALPHABET[i]) {
                    letterCounts[i]++;
                    totalLetters++;
                    break;
                }

            }
        }

        double chiSquare = 0.0;

        // Compare observed vs expected frequencies
        for (int i = 0; i < letterCounts.length; i++) {
            double observed = letterCounts[i];

            // Expected count based on English frequency distribution
            double expected = totalLetters * ARABIC_FREQUENCIES[i] / 100;

            // Chi-square formula: Σ (O - E)^2 / E
            chiSquare += Math.pow(observed - expected, 2) / expected;
        }

        return chiSquare;
    }


    }


