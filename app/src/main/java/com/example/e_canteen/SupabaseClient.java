package com.example.e_canteen;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * All Supabase HTTP calls go through ONE shared OkHttpClient.
 *
 * Re-using the client keeps connections open (HTTP/2, keep-alive), so only the
 * first request pays for the TCP + TLS handshake. Previously every request
 * built a new client / connection, which made each call noticeably slower.
 */
public class SupabaseClient {

    private static final MediaType JSON =
            MediaType.get("application/json; charset=utf-8");

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build();

    /** The shared client (also used for image uploads). */
    public static OkHttpClient http() {
        return HTTP;
    }

    // ------------------------------------------------------------------
    // Core
    // ------------------------------------------------------------------

    private static final class Result {
        final int code;
        final String text;

        Result(int code, String text) {
            this.code = code;
            this.text = text;
        }

        boolean ok() {
            return code >= 200 && code < 300;
        }
    }

    private static Result execute(
            String endpoint,
            String method,
            JSONObject body,
            String accessToken,
            String prefer
    ) throws Exception {

        Request.Builder builder = new Request.Builder()
                .url(SupabaseConfig.PROJECT_URL + endpoint)
                .addHeader("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                .addHeader("Accept", "application/json");

        if (accessToken != null) {
            builder.addHeader("Authorization", "Bearer " + accessToken);
        }

        if (prefer != null && !prefer.isEmpty()) {
            builder.addHeader("Prefer", prefer);
        }

        RequestBody requestBody = body == null
                ? null
                : RequestBody.create(body.toString(), JSON);

        switch (method.toUpperCase()) {

            case "GET":
                builder.get();
                break;

            case "POST":
                builder.post(requestBody != null
                        ? requestBody
                        : RequestBody.create("", JSON));
                break;

            case "PATCH":
                if (requestBody == null) {
                    throw new IllegalArgumentException(
                            "PATCH requires a request body");
                }
                builder.patch(requestBody);
                break;

            case "DELETE":
                builder.delete();
                break;

            default:
                throw new IllegalArgumentException(
                        "Unsupported HTTP method: " + method);
        }

        try (Response response = HTTP.newCall(builder.build()).execute()) {

            String text = response.body() != null
                    ? response.body().string()
                    : "";

            return new Result(response.code(), text);
        }
    }

    // ------------------------------------------------------------------
    // Auth
    // ------------------------------------------------------------------

    private static JSONObject authRequest(
            String endpoint, JSONObject body) throws Exception {

        Result r = execute(endpoint, "POST", body, null, null);

        if (!r.ok()) {
            String message = "Request failed (" + r.code + ")";

            try {
                JSONObject error = new JSONObject(r.text);

                message = error.optString("msg",
                        error.optString("message",
                                error.optString("error_description",
                                        message)));

            } catch (Exception ignored) {
                if (!r.text.isEmpty()) {
                    message = r.text;
                }
            }

            throw new Exception(message);
        }

        return r.text.isEmpty() ? new JSONObject() : new JSONObject(r.text);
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

        return authRequest("/auth/v1/signup", body);
    }

    // LOGIN
    public static JSONObject login(
            String email,
            String password
    ) throws Exception {

        JSONObject body = new JSONObject();
        body.put("email", email);
        body.put("password", password);

        return authRequest("/auth/v1/token?grant_type=password", body);
    }

    // ------------------------------------------------------------------
    // Data
    // ------------------------------------------------------------------

    // GET USER PROFILE ROLE
    public static String getUserRole(
            String userId,
            String accessToken
    ) throws Exception {

        Result r = execute(
                "/rest/v1/profiles?id=eq." + userId + "&select=role",
                "GET", null, accessToken, null);

        // Show the actual Supabase error instead of hiding it.
        if (!r.ok()) {
            throw new Exception("Profile request failed. HTTP "
                    + r.code + ": " + r.text);
        }

        JSONArray profiles = new JSONArray(r.text);

        if (profiles.length() == 0) {
            throw new Exception(
                    "User profile not found. User ID: " + userId);
        }

        return profiles.getJSONObject(0).getString("role");
    }

    // GET ARRAY DATA FROM SUPABASE
    public static JSONArray getArray(
            String endpoint,
            String accessToken
    ) throws Exception {

        return requestArray(endpoint, "GET", null, accessToken, null);
    }

    public static JSONObject getUserProfile(
            String userId, String accessToken) throws Exception {

        String endpoint =
                "/rest/v1/profiles?id=eq." + userId
                        + "&select=id,full_name,email,role,student_id,"
                        + "department,employee_id,phone_number";

        JSONArray profiles = getArray(endpoint, accessToken);

        if (profiles.length() == 0) {
            throw new Exception("User profile not found.");
        }

        return profiles.getJSONObject(0);
    }

    // REUSABLE SUPABASE TABLE / RPC REQUEST
    public static JSONArray requestArray(
            String endpoint,
            String method,
            JSONObject body,
            String accessToken,
            String prefer
    ) throws Exception {

        Result r = execute(endpoint, method, body, accessToken, prefer);

        if (!r.ok()) {
            throw new Exception("Supabase request failed. HTTP "
                    + r.code + ": " + r.text);
        }

        if (r.text.isEmpty()) {
            return new JSONArray();
        }

        return new JSONArray(r.text);
    }
}
