package app.still.android;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.widget.ImageView;

import app.still.Prompts;
import app.still.R;

import java.io.IOException;
import java.util.UUID;

final class PromptImages {
    static Bitmap load(Context context, UUID image) {
        if (image == null) return null;
        var prompts = new Prompts(context.getFilesDir().toPath());
        return BitmapFactory.decodeFile(prompts.image(image).toString());
    }

    static Bitmap decode(Context context, Uri uri) throws IOException {
        var source = ImageDecoder.createSource(context.getContentResolver(), uri);
        return ImageDecoder.decodeBitmap(source, (decoder, info, ignored) -> {
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            int width = info.getSize().getWidth();
            int height = info.getSize().getHeight();
            float scale = Math.min(1f, 960f / Math.max(width, height));
            decoder.setTargetSize(Math.max(1, Math.round(width * scale)),
                    Math.max(1, Math.round(height * scale)));
        });
    }

    static void show(ImageView view, UUID image, Ui ui) {
        Bitmap photo = load(view.getContext(), image);
        view.setAdjustViewBounds(true);
        if (photo == null) {
            view.setImageResource(R.drawable.lake);
            view.setScaleType(ImageView.ScaleType.FIT_XY);
        } else {
            view.setMaxHeight(ui.dp(220));
            view.setScaleType(ImageView.ScaleType.FIT_CENTER);
            view.setImageBitmap(photo);
        }
    }

    static Bitmap thumbnail(Bitmap photo) {
        int side = Math.min(photo.getWidth(), photo.getHeight());
        int left = (photo.getWidth() - side) / 2;
        int top = (photo.getHeight() - side) / 2;
        Bitmap square = Bitmap.createBitmap(photo, left, top, side, side);
        return Bitmap.createScaledBitmap(square, 160, 160, true);
    }

    // Android's expanded picture template center-crops. Leave room around the
    // whole image, especially for portraits, as the available height varies.
    static Bitmap expanded(Bitmap photo) {
        Bitmap picture = Bitmap.createBitmap(720, 420, Bitmap.Config.ARGB_8888);
        var placement = new Matrix();
        placement.setRectToRect(new RectF(0, 0, photo.getWidth(), photo.getHeight()),
                new RectF(60, 66, 660, 354), Matrix.ScaleToFit.CENTER);
        new Canvas(picture).drawBitmap(photo, placement, new Paint(Paint.FILTER_BITMAP_FLAG));
        return picture;
    }
}
