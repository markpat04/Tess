package th.family.slipledger.core.ocr

import ai.onnxruntime.*
import android.content.Context
import android.graphics.Bitmap
import java.nio.FloatBuffer
import kotlin.math.*
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.*
import org.opencv.imgproc.Imgproc

data class OcrLine(val text: String, val confidence: Float, val x: Float, val y: Float)

/**
 * The ONNX/OpenCV engine. Not thread-safe: production code reaches it only through
 * [OnnxSlipReader], which confines it to one thread.
 */
class OpenThaiOcr(context: Context, xnnpack: Boolean = false) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val options =
        OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(2)
            setInterOpNumThreads(1)
            addConfigEntry("session.intra_op.allow_spinning", "0")
            if (xnnpack) addXnnpack(mapOf("intra_op_num_threads" to "2"))
        }
    private val detector =
        env.createSession(context.assets.open("ocr/det.onnx").use { it.readBytes() }, options)
    private val recognizer =
        env.createSession(context.assets.open("ocr/rec.onnx").use { it.readBytes() }, options)
    private val chars =
        listOf("") +
            context.assets.open("ocr/rec_dict.txt").bufferedReader().use {
                it.readLines().filter(String::isNotEmpty)
            } +
            listOf(" ")

    init {
        check(OpenCVLoader.initLocal()) { "OpenCV initialization failed" }
    }

    fun read(bitmap: Bitmap): List<OcrLine> {
        val rgba = Mat()
        val image = Mat()
        Utils.bitmapToMat(bitmap, rgba)
        Imgproc.cvtColor(rgba, image, Imgproc.COLOR_RGBA2BGR)
        rgba.release()
        try {
            val boxes = detect(image)
            return boxes
                .mapNotNull { box ->
                    val crop = crop(image, box)
                    try {
                        val (text, confidence) = recognize(crop)
                        if (text.isBlank()) null
                        else
                            OcrLine(
                                text,
                                confidence,
                                box.minOf { it.x }.toFloat(),
                                box.minOf { it.y }.toFloat(),
                            )
                    } finally {
                        crop.release()
                    }
                }
                .sortedWith(compareBy<OcrLine> { (it.y / 12).roundToInt() }.thenBy { it.x })
        } finally {
            image.release()
        }
    }

    private fun detect(image: Mat): List<Array<Point>> {
        val pad = max(8, (min(image.rows(), image.cols()) * .05).toInt())
        val bordered = Mat()
        val resized = Mat()
        Core.copyMakeBorder(
            image,
            bordered,
            pad,
            pad,
            pad,
            pad,
            Core.BORDER_CONSTANT,
            Scalar(255.0, 255.0, 255.0),
        )
        val scale = min(1280.0 / max(bordered.rows(), bordered.cols()), 4.0)
        val h = max(32, (bordered.rows() * scale / 32).roundToInt() * 32)
        val w = max(32, (bordered.cols() * scale / 32).roundToInt() * 32)
        Imgproc.resize(bordered, resized, Size(w.toDouble(), h.toDouble()))
        val pixels = ByteArray(h * w * 3)
        resized.get(0, 0, pixels)
        val mean = floatArrayOf(.485f, .456f, .406f)
        val std = floatArrayOf(.229f, .224f, .225f)
        val input = FloatArray(3 * h * w)
        for (i in 0 until h * w) for (c in 0..2) input[c * h * w + i] =
            ((pixels[i * 3 + c].toInt() and 255) / 255f - mean[c]) / std[c]
        val prob: FloatArray
        val shape: LongArray
        OnnxTensor.createTensor(
                env,
                FloatBuffer.wrap(input),
                longArrayOf(1, 3, h.toLong(), w.toLong()),
            )
            .use { tensor ->
                detector.run(mapOf(detector.inputNames.first() to tensor)).use { result ->
                    val out = result[0] as OnnxTensor
                    shape = out.info.shape
                    prob = FloatArray(out.floatBuffer.remaining()).also { out.floatBuffer.get(it) }
                }
            }
        val ph = shape[shape.size - 2].toInt()
        val pw = shape.last().toInt()
        val probability = Mat(ph, pw, CvType.CV_32F).apply { put(0, 0, prob) }
        val mask =
            Mat(ph, pw, CvType.CV_8U).apply {
                put(0, 0, ByteArray(ph * pw) { if (prob[it] > .3f) 255.toByte() else 0 })
            }
        val contours = ArrayList<MatOfPoint>()
        val hierarchy = Mat()
        Imgproc.findContours(
            mask,
            contours,
            hierarchy,
            Imgproc.RETR_LIST,
            Imgproc.CHAIN_APPROX_SIMPLE,
        )
        val boxes = ArrayList<Array<Point>>()
        for (contour in contours.take(3000)) {
            val points = MatOfPoint2f(*contour.toArray())
            try {
                val rect = Imgproc.minAreaRect(points)
                if (min(rect.size.width, rect.size.height) < 3) continue
                val roiMask = Mat.zeros(ph, pw, CvType.CV_8U)
                val polygon =
                    MatOfPoint().apply {
                        val p = Array(4) { Point() }
                        rect.points(p)
                        fromArray(*p)
                    }
                Imgproc.fillPoly(roiMask, listOf(polygon), Scalar(1.0))
                val score = Core.mean(probability, roiMask).`val`[0]
                roiMask.release()
                polygon.release()
                if (score < .6) continue
                val distance = rect.size.area() * 1.5 / (2 * (rect.size.width + rect.size.height))
                rect.size.width += 2 * distance
                rect.size.height += 2 * distance
                val raw = Array(4) { Point() }
                rect.points(raw)
                val ordered = order(raw)
                boxes.add(
                    ordered
                        .map {
                            Point(
                                (it.x * bordered.cols() / pw - pad).coerceIn(
                                    0.0,
                                    image.cols() - 1.0,
                                ),
                                (it.y * bordered.rows() / ph - pad).coerceIn(
                                    0.0,
                                    image.rows() - 1.0,
                                ),
                            )
                        }
                        .toTypedArray()
                )
            } finally {
                points.release()
            }
        }
        contours.forEach { it.release() }
        listOf(probability, mask, hierarchy, bordered, resized).forEach { it.release() }
        return boxes
    }

    private fun order(p: Array<Point>): Array<Point> {
        val sorted = p.sortedBy { it.x }
        val l = sorted.take(2).sortedBy { it.y }
        val r = sorted.takeLast(2).sortedBy { it.y }
        return arrayOf(l[0], r[0], r[1], l[1])
    }

    private fun crop(image: Mat, p: Array<Point>): Mat {
        fun distance(a: Point, b: Point) = hypot(a.x - b.x, a.y - b.y)
        val w = max(1, max(distance(p[0], p[1]), distance(p[2], p[3])).toInt())
        val h = max(1, max(distance(p[0], p[3]), distance(p[1], p[2])).toInt())
        val src = MatOfPoint2f(*p)
        val dst =
            MatOfPoint2f(
                Point(0.0, 0.0),
                Point(w.toDouble(), 0.0),
                Point(w.toDouble(), h.toDouble()),
                Point(0.0, h.toDouble()),
            )
        val matrix = Imgproc.getPerspectiveTransform(src, dst)
        val out = Mat()
        Imgproc.warpPerspective(
            image,
            out,
            matrix,
            Size(w.toDouble(), h.toDouble()),
            Imgproc.INTER_CUBIC,
            Core.BORDER_REPLICATE,
        )
        src.release()
        dst.release()
        matrix.release()
        if (h >= 1.5 * w) Core.rotate(out, out, Core.ROTATE_90_COUNTERCLOCKWISE)
        return out
    }

    private fun recognize(crop: Mat): Pair<String, Float> {
        val w = ceil(48.0 * crop.cols() / crop.rows()).toInt().coerceIn(16, 3200)
        val resized = Mat()
        val gray = Mat()
        Imgproc.resize(crop, resized, Size(w.toDouble(), 48.0))
        Imgproc.cvtColor(resized, gray, Imgproc.COLOR_BGR2GRAY)
        val pixels = ByteArray(48 * w)
        gray.get(0, 0, pixels)
        val bg =
            IntArray(w) { x ->
                val margins =
                    (0 until 8).map { pixels[it * w + x].toInt() and 255 } +
                        (40 until 48).map { pixels[it * w + x].toInt() and 255 }
                val sorted = margins.sorted()
                (sorted[7] + sorted[8]) / 2
            }
        val smooth =
            IntArray(w) { x -> (-24..24).map { bg[(x + it).coerceIn(0, w - 1)] }.sorted()[24] }
        val differences =
            IntArray(pixels.size) { abs((pixels[it].toInt() and 255) - smooth[it % w]) }
        val histogram = IntArray(256)
        differences.forEach { histogram[it]++ }
        var count = 0
        var hi = 24
        for (i in 0..255) {
            count += histogram[i]
            if (count >= pixels.size * .98) {
                hi = max(24, i)
                break
            }
        }
        val input =
            FloatArray(3 * 48 * w) { i ->
                val g = (255 - (differences[i % (48 * w)] * 255f / hi).coerceIn(0f, 255f)).toInt()
                (g / 255f - .5f) / .5f
            }
        resized.release()
        gray.release()
        OnnxTensor.createTensor(env, FloatBuffer.wrap(input), longArrayOf(1, 3, 48, w.toLong()))
            .use { tensor ->
                recognizer.run(mapOf(recognizer.inputNames.first() to tensor)).use { result ->
                    val out = result[0] as OnnxTensor
                    val shape = out.info.shape
                    val classes = shape.last().toInt()
                    val frames = shape[shape.size - 2].toInt()
                    val probs =
                        FloatArray(out.floatBuffer.remaining()).also { out.floatBuffer.get(it) }
                    var previous = -1
                    var sum = 0f
                    var n = 0
                    val text = buildString {
                        for (t in 0 until frames) {
                            var best = 0
                            for (c in 1 until classes) if (
                                probs[t * classes + c] > probs[t * classes + best]
                            )
                                best = c
                            if (best != 0 && best != previous) {
                                append(chars.getOrElse(best) { "" })
                                sum += probs[t * classes + best]
                                n++
                            }
                            previous = best
                        }
                    }
                    return text to if (n == 0) 0f else sum / n
                }
            }
    }

    override fun close() {
        detector.close()
        recognizer.close()
        options.close()
    }
}
