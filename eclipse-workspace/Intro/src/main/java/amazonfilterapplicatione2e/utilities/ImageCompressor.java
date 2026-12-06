package main.java.amazonfilterapplicatione2e.utilities;

import java.io.File;
import java.io.IOException;

import net.coobird.thumbnailator.Thumbnails;

// Rewrites a screenshot with a lower quality to save space (Thumbnailator). ScreenshotUtilUpdated uses it when compressImage=true; the quality is imageCompressionQuality.
public class ImageCompressor {

	// Writes a compressed copy of src to outPutPath (same size in pixels, lower quality).
	// It does NOT catch the IOException: the caller (ScreenshotUtilUpdated.capture) catches it and saves the normal,
	// uncompressed screenshot instead, so a failed compression never stops a test and the screenshot is never lost.
	public static void compressImage(File src, String outPutPath, double outPutQuality) throws IOException {
		Thumbnails.of(src)
				.scale(1)
				.outputQuality(outPutQuality)
				.toFile(new File(outPutPath));
	}
}
