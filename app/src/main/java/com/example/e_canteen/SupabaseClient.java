
package com.example.e_canteen;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class SupabaseClient {

    private static final int TIMEOUT = 15000;

    private static JSONObject request(
            String endpoint,
            String method,
            JSONObject body,
            String accessToken
    ) throws Exception {

        URL url = new URL(
                SupabaseConfig.PROJECT_URL + endpoint
        );

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        connection.setRequestMethod(method);
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);

        connection.setRequestProperty(
                "apikey",
                SupabaseConfig.PUBLISHABLE_KEY
        );

        connection.setRequestProperty(
                "Content-Type",
                "application/json"
        );

        connection.setRequestProperty(
                "Accept",
                "application/json"
        );

        if (accessToken != null) {
            connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + accessToken
            );
        }

        if (body != null) {
            connection.setDoOutput(true);

            try (OutputStream output =
                         connection.getOutputStream()) {

                output.write(
                        body.toString().getBytes(StandardCharsets.UTF_8)
                );
            }
        }

        int responseCode = connection.getResponseCode();

        InputStream stream = responseCode >= 200
                && responseCode < 300
                ? connection.getInputStream()
                : connection.getErrorStream();

        StringBuilder response = new StringBuilder();

        if (stream != null) {
            try (BufferedReader reader =
                         new BufferedReader(
                                 new InputStreamReader(
                                         stream,
                                         StandardCharsets.UTF_8
                                 ))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }
        }

        connection.disconnect();

        String responseText = response.toString();

        if (responseCode < 200 || responseCode >= 300) {
            String message = "Request failed (" + responseCode + ")";

            try {
                JSONObject error = new JSONObject(responseText);

                message = error.optString(
                        "msg",
                        error.optString(
                                "message",
                                error.optString(
                                        "error_description",
                                        message
                                )
                        )
                );

            } catch (Exception ignored) {
                if (!responseText.isEmpty()) {
                    message = responseText;
                }
            }

            throw new Exception(message);
        }

        if (responseText.isEmpty()) {
            return new JSONObject();
        }

        return new JSONObject(responseText);
    }

    // STUDENT REGISTRATION

    public static JSONObject registerStudent(
            String name,
            String email,
            String password,
            String studentId,
            String department
    ) throws Exception {

        JSONObject metadata = new JSONObject();

        metadata.put("full_name", name);
        metadata.put("student_id", studentId);
        metadata.put("department", department);

        JSONObject body = new JSONObject();

        body.put("email", email);
        body.put("password", password);
        body.put("data", metadata);

        return request(
                "/auth/v1/signup",
                "POST",
                body,
                null
        );
    }

    // LOGIN

    public static JSONObject login(
            String email,
            String password
    ) throws Exception {

        JSONObject body = new JSONObject();

        body.put("email", email);
        body.put("password", password);

        return request(
                "/auth/v1/token?grant_type=password",
                "POST",
                body,
                null
        );
    }

    // GET USER PROFILE ROLE



    public static String getUserRole(
            String userId,
            String accessToken
    ) throws Exception {

        URL url = new URL(
                SupabaseConfig.PROJECT_URL
                        + "/rest/v1/profiles?id=eq."
                        + userId
                        + "&select=role"
        );

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("GET");
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);

        connection.setRequestProperty(
                "apikey",
                SupabaseConfig.PUBLISHABLE_KEY
        );

        connection.setRequestProperty(
                "Authorization",
                "Bearer " + accessToken
        );

        connection.setRequestProperty(
                "Accept",
                "application/json"
        );

        int responseCode = connection.getResponseCode();

        InputStream stream = responseCode >= 200
                && responseCode < 300
                ? connection.getInputStream()
                : connection.getErrorStream();

        StringBuilder response = new StringBuilder();

        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            stream,
                            StandardCharsets.UTF_8
                    ))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }
        }

        connection.disconnect();

        String responseText = response.toString();

        // Show the actual Supabase error instead of hiding it.
        if (responseCode < 200 || responseCode >= 300) {
            throw new Exception(
                    "Profile request failed. HTTP "
                            + responseCode
                            + ": "
                            + responseText
            );
        }

        JSONArray profiles = new JSONArray(responseText);

        if (profiles.length() == 0) {
            throw new Exception(
                    "User profile not found. User ID: " + userId
            );
        }

        return profiles.getJSONObject(0).getString("role");
    }

    // GET ARRAY DATA FROM SUPABASE
    public static JSONArray getArray(
            String endpoint,
            String accessToken
    ) throws Exception {

        String baseUrl = SupabaseConfig.PROJECT_URL;

        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }

        String path = endpoint.startsWith("/")
                ? endpoint
                : "/" + endpoint;

        URL url = new URL(baseUrl + path);

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("GET");
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);

        connection.setRequestProperty(
                "apikey",
                SupabaseConfig.PUBLISHABLE_KEY
        );

        connection.setRequestProperty(
                "Authorization",
                "Bearer " + accessToken
        );

        connection.setRequestProperty(
                "Accept",
                "application/json"
        );

        int responseCode = connection.getResponseCode();

        InputStream stream = responseCode >= 200
                && responseCode < 300
                ? connection.getInputStream()
                : connection.getErrorStream();

        StringBuilder response = new StringBuilder();

        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            stream,
                            StandardCharsets.UTF_8))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }
        }

        connection.disconnect();

        String responseText = response.toString();

        if (responseCode < 200 || responseCode >= 300) {
            throw new Exception(
                    "Supabase request failed. HTTP "
                            + responseCode + ": " + responseText
            );
        }

        return new JSONArray(responseText);
    }


    public static JSONObject getUserProfile(
            String userId, String accessToken) throws Exception {

        String endpoint =
                "/rest/v1/profiles?id=eq." + userId
                        + "&select=id,full_name,email,role,student_id,department,employee_id,phone_number";

        JSONArray profiles = getArray(endpoint, accessToken);

        if (profiles.length() == 0) {
            throw new Exception("User profile not found.");
        }

        return profiles.getJSONObject(0);
    }

    // REUSABLE SUPABASE TABLE REQUEST
    public static JSONArray requestArray(
            String endpoint,
            String method,
            JSONObject body,
            String accessToken,
            String prefer
    ) throws Exception {

        OkHttpClient client = new OkHttpClient();

        MediaType jsonType = MediaType.get(
                "application/json; charset=utf-8"
        );

        Request.Builder builder = new Request.Builder()
                .url(SupabaseConfig.PROJECT_URL + endpoint)
                .addHeader(
                        "apikey",
                        SupabaseConfig.PUBLISHABLE_KEY
                )
                .addHeader(
                        "Authorization",
                        "Bearer " + accessToken
                )
                .addHeader("Accept", "application/json");

        if (prefer != null && !prefer.isEmpty()) {
            builder.addHeader("Prefer", prefer);
        }

        RequestBody requestBody = body == null
                ? null
                : RequestBody.create(body.toString(), jsonType);

        switch (method.toUpperCase()) {

            case "GET":
                builder.get();
                break;

            case "POST":
                builder.post(
                        requestBody != null
                                ? requestBody
                                : RequestBody.create("", jsonType)
                );
                break;

            case "PATCH":
                if (requestBody == null) {
                    throw new IllegalArgumentException(
                            "PATCH requires a request body"
                    );
                }
                builder.patch(requestBody);
                break;

            case "DELETE":
                builder.delete();
                break;

            default:
                throw new IllegalArgumentException(
                        "Unsupported HTTP method: " + method
                );
        }

        Request request = builder.build();

        try (Response response = client.newCall(request).execute()) {

            String responseText = response.body() != null
                    ? response.body().string()
                    : "";

            if (!response.isSuccessful()) {
                throw new Exception(
                        "Supabase request failed. HTTP "
                                + response.code()
                                + ": "
                                + responseText
                );
            }

            if (responseText.isEmpty()) {
                return new JSONArray();
            }

            return new JSONArray(responseText);
        }
    }

}
