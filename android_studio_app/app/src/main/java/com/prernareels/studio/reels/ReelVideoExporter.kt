package com.prernareels.studio.reels

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.prernareels.studio.data.IgAccount
import java.io.File
import java.io.FileInputStream

object ReelVideoExporter {

    private const val VIDEO_WIDTH = 720
    private const val VIDEO_HEIGHT = 1280
    private const val FPS = 24
    private const val BIT_RATE = 3_200_000

    /**
     * Universally exports an animated 9:16 H.264 MP4 Reel directly on-device using MediaCodec + MediaMuxer.
     * Uses COLOR_FormatYUV420Flexible + getInputImage() so it works cleanly across Qualcomm, MediaTek, Exynos, Tensor & Unisoc.
     */
    fun exportMp4(
        ctx: Context,
        config: ReelConfig,
        account: IgAccount,
        onProgress: (fraction: Float, currentFrame: Int, totalFrames: Int) -> Unit,
    ): Result<File> {
        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
        // Clean older temp reels
        dir.listFiles()?.forEach { f ->
            if (f.name.startsWith("reel_export_") && f.name.endsWith(".mp4")) {
                runCatching { f.delete() }
            }
        }
        val outFile = File(dir, "reel_export_${System.currentTimeMillis()}.mp4")
        val effectiveSec = (config.durationSec.toFloat() / config.speed.coerceIn(0.5f, 2.0f)).coerceIn(2f, 20f)
        val totalFrames = (effectiveSec * FPS).toInt().coerceAtLeast(48)

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        val bmp = Bitmap.createBitmap(VIDEO_WIDTH, VIDEO_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val argb = IntArray(VIDEO_WIDTH * VIDEO_HEIGHT)

        return try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, VIDEO_WIDTH, VIDEO_HEIGHT).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()

            for (frameIdx in 0 until totalFrames) {
                val p = frameIdx.toFloat() / (totalFrames - 1).coerceAtLeast(1)
                ReelFrameRenderer.drawFrame(ctx, canvas, VIDEO_WIDTH, VIDEO_HEIGHT, p, config, account)
                bmp.getPixels(argb, 0, VIDEO_WIDTH, 0, 0, VIDEO_WIDTH, VIDEO_HEIGHT)

                val inIdx = encoder.dequeueInputBuffer(10_000L)
                if (inIdx >= 0) {
                    val img = encoder.getInputImage(inIdx)
                    if (img != null) {
                        fillYuvImage(img, argb, VIDEO_WIDTH, VIDEO_HEIGHT)
                        val ptsUs = frameIdx * 1_000_000L / FPS
                        encoder.queueInputBuffer(inIdx, 0, VIDEO_WIDTH * VIDEO_HEIGHT * 3 / 2, ptsUs, 0)
                    } else {
                        val buf = encoder.getInputBuffer(inIdx)
                        if (buf != null) {
                            buf.clear()
                            val yuv = encodeNV21toNV12(argb, VIDEO_WIDTH, VIDEO_HEIGHT)
                            buf.put(yuv)
                            val ptsUs = frameIdx * 1_000_000L / FPS
                            encoder.queueInputBuffer(inIdx, 0, yuv.size, ptsUs, 0)
                        }
                    }
                }

                // Drain encoded output buffers
                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 0L)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val outBuf = encoder.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0 && muxerStarted && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                        }
                        else -> break
                    }
                }

                if (frameIdx % 3 == 0 || frameIdx == totalFrames - 1) {
                    onProgress((frameIdx + 1).toFloat() / totalFrames, frameIdx + 1, totalFrames)
                }
            }

            // Signal EOS and flush remaining packets
            val eosIdx = encoder.dequeueInputBuffer(10_000L)
            if (eosIdx >= 0) {
                encoder.queueInputBuffer(eosIdx, 0, 0, totalFrames * 1_000_000L / FPS, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
            var done = false
            var safety = 0
            while (!done && safety < 200) {
                safety++
                val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0 && muxerStarted && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) done = true
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (safety > 25) done = true
                    }
                }
            }

            if (outFile.exists() && outFile.length() > 15_000L) {
                val finalFile = if (config.audioUriString.isNotBlank()) {
                    tryMuxAudioTrack(ctx, outFile, config.audioUriString, (effectiveSec * 1_000_000L).toLong())
                } else outFile
                Result.success(finalFile)
            } else {
                Result.failure(IllegalStateException("Video file was empty or incomplete."))
            }
        } catch (e: Exception) {
            runCatching { outFile.delete() }
            Result.failure(e)
        } finally {
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { bmp.recycle() }
        }
    }

    private fun fillYuvImage(image: Image, argb: IntArray, w: Int, h: Int) {
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixStride = yPlane.pixelStride
        val uRowStride = uPlane.rowStride
        val uPixStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixStride = vPlane.pixelStride

        var idx = 0
        for (y in 0 until h) {
            val yRowOff = y * yRowStride
            val uvRowOffU = (y shr 1) * uRowStride
            val uvRowOffV = (y shr 1) * vRowStride
            for (x in 0 until w) {
                val c = argb[idx++]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val luma = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                yBuf.put(yRowOff + x * yPixStride, luma.toByte())
                if ((y and 1) == 0 && (x and 1) == 0) {
                    val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val cx = x shr 1
                    uBuf.put(uvRowOffU + cx * uPixStride, u.toByte())
                    vBuf.put(uvRowOffV + cx * vPixStride, v.toByte())
                }
            }
        }
    }

    private fun encodeNV21toNV12(argb: IntArray, w: Int, h: Int): ByteArray {
        val out = ByteArray(w * h * 3 / 2)
        var yIdx = 0
        var uvIdx = w * h
        var i = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = argb[i++]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                out[yIdx++] = ((((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)).toByte()
                if ((y and 1) == 0 && (x and 1) == 0 && uvIdx + 1 < out.size) {
                    out[uvIdx++] = ((((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)).toByte()
                    out[uvIdx++] = ((((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)).toByte()
                }
            }
        }
        return out
    }

    fun saveVideoToGallery(ctx: Context, mp4File: File, displayName: String): Boolean = runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "$displayName.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/PrernaReels")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = ctx.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        ctx.contentResolver.openOutputStream(uri)?.use { out ->
            FileInputStream(mp4File).use { input -> input.copyTo(out) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            ctx.contentResolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)

    fun shareReel(ctx: Context, mp4File: File, caption: String) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", mp4File)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, "Share Reel to Instagram"))
    }

    private fun tryMuxAudioTrack(ctx: Context, videoFile: File, audioUriStr: String, maxDurationUs: Long): File {
        val merged = File(videoFile.parentFile, "reel_av_${System.currentTimeMillis()}.mp4")
        val videoEx = MediaExtractor()
        val audioEx = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            videoEx.setDataSource(videoFile.absolutePath)
            audioEx.setDataSource(ctx, Uri.parse(audioUriStr), null)

            var vTrack = -1
            for (i in 0 until videoEx.trackCount) {
                val fmt = videoEx.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) {
                    vTrack = i
                    break
                }
            }
            var aTrack = -1
            for (i in 0 until audioEx.trackCount) {
                val fmt = audioEx.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime == MediaFormat.MIMETYPE_AUDIO_AAC || mime.startsWith("audio/mp4")) {
                    aTrack = i
                    break
                }
            }
            if (vTrack < 0 || aTrack < 0) return videoFile

            videoEx.selectTrack(vTrack)
            audioEx.selectTrack(aTrack)

            muxer = MediaMuxer(merged.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outV = muxer.addTrack(videoEx.getTrackFormat(vTrack))
            val outA = muxer.addTrack(audioEx.getTrackFormat(aTrack))
            muxer.start()

            val buf = java.nio.ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            while (true) {
                val size = videoEx.readSampleData(buf, 0)
                if (size < 0) break
                info.offset = 0
                info.size = size
                info.presentationTimeUs = videoEx.sampleTime
                info.flags = if ((videoEx.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                muxer.writeSampleData(outV, buf, info)
                videoEx.advance()
            }

            while (true) {
                val size = audioEx.readSampleData(buf, 0)
                if (size < 0) break
                val pts = audioEx.sampleTime
                if (pts > maxDurationUs) break
                info.offset = 0
                info.size = size
                info.presentationTimeUs = pts
                info.flags = if ((audioEx.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                muxer.writeSampleData(outA, buf, info)
                audioEx.advance()
            }

            muxer.stop()
            muxer.release()
            muxer = null
            if (merged.exists() && merged.length() > 15_000L) {
                runCatching { videoFile.delete() }
                merged
            } else {
                videoFile
            }
        } catch (_: Exception) {
            runCatching { merged.delete() }
            videoFile
        } finally {
            runCatching { muxer?.release() }
            runCatching { videoEx.release() }
            runCatching { audioEx.release() }
        }
    }
}
