package main.java.amazonfilterapplicatione2e.utilities;

import java.io.File;
import java.io.IOException;

import net.coobird.thumbnailator.Thumbnails;

// Rewrites a screenshot with a lower quality to save space (Thumbnailator). ScreenshotUtilUpdated uses it when compressImage=true; the quality is imageCompressionQuality.
public class ImageCompressor {

	public static void compressImage(File src , String outPutPath, double outPutQuality) {
		
		try {
			Thumbnails.of(src)
			.scale(1)
			.outputQuality(outPutQuality)
			.toFile(new File(outPutPath));
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}
}
