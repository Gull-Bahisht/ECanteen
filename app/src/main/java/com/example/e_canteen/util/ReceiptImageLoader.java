package com.example.e_canteen.util;

import android.content.Context;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.example.e_canteen.SupabaseConfig;
import com.example.e_canteen.repository.OrderRepository;

/** Loads a screenshot from the PRIVATE bucket using the user's login token. */
public final class ReceiptImageLoader {

    private ReceiptImageLoader() {
    }

    public static void load(Context context, String imagePath,
                            String accessToken, ImageView target) {

        String url = SupabaseConfig.PROJECT_URL
                + "/storage/v1/object/authenticated/"
                + OrderRepository.RECEIPT_BUCKET + "/" + imagePath;

        GlideUrl glideUrl = new GlideUrl(
                url,
                new LazyHeaders.Builder()
                        .addHeader("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                        .addHeader("Authorization", "Bearer " + accessToken)
                        .build());

        Glide.with(context)
                .load(glideUrl)
                .fitCenter()
                .into(target);
    }
}
