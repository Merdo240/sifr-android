package com.sifr.app.bluetooth.protocol

import com.sifr.app.core.constants.SyncConstants
import com.sifr.app.core.validation.ProtocolValidator
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Length-prefixed binary framing codec over RFCOMM streams.
 * Enforces strict upper bounds to prevent memory exhaustion / DoS.
 */
object WireFrameCodec {

    class FrameProtocolException(message: String, cause: Throwable? = null) :
        IOException(message, cause)

    fun writeFrame(outputStream: OutputStream, payload: ByteArray) {
        if (!ProtocolValidator.isValidFrameLength(payload.size)) {
            throw FrameProtocolException("Invalid outbound frame size: ${payload.size}")
        }
        val dataOut = DataOutputStream(outputStream)
        dataOut.writeInt(payload.size)
        dataOut.write(payload)
        dataOut.flush()
    }

    fun readFrame(inputStream: InputStream): ByteArray {
        val dataIn = DataInputStream(inputStream)
        val length = try {
            dataIn.readInt()
        } catch (ex: EOFException) {
            throw FrameProtocolException("Peer closed the connection", ex)
        }
        if (!ProtocolValidator.isValidFrameLength(length)) {
            throw FrameProtocolException("Rejected frame with invalid length: $length")
        }
        val buffer = ByteArray(length)
        try {
            dataIn.readFully(buffer)
        } catch (ex: EOFException) {
            throw FrameProtocolException("Unexpected end of stream while reading frame", ex)
        }
        return buffer
    }

    fun writeJsonText(outputStream: OutputStream, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.size > SyncConstants.MAX_FRAME_SIZE_BYTES) {
            throw FrameProtocolException("Serialized payload exceeds max frame size")
        }
        writeFrame(outputStream, bytes)
    }

    fun readJsonText(inputStream: InputStream): String {
        return readFrame(inputStream).toString(Charsets.UTF_8)
    }
}
