package it.niedermann.android.markdown.markwon.plugins;

import android.content.Context;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import com.bumptech.glide.RequestBuilder;

import io.noties.markwon.image.AsyncDrawable;
import it.niedermann.android.markdown.R;

public class InterceptableGlideStore extends CustomGlideStore {

    private final GlideInterceptor glideInterceptor;

    public InterceptableGlideStore(@NonNull Context context,
                                   @NonNull GlideInterceptor glideInterceptor) {
        super(context);
        this.glideInterceptor = glideInterceptor;
    }

    @NonNull
    @Override
    public RequestBuilder<Drawable> load(@NonNull AsyncDrawable drawable) {
        if (glideInterceptor.shouldRenderImage(drawable.getDestination())) {
            return super.load(drawable);
        }
        return requestManager.load(R.drawable.ic_baseline_image_24);
    }

}