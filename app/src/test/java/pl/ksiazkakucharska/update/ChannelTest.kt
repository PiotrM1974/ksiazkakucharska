package pl.ksiazkakucharska.update

import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64

class ChannelTest {
    @Test fun signatureCoversAllMetadata() {
        val key = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val hash = "a".repeat(64)
        val ref = "b".repeat(40)
        val payload = """{"format":1,"package":"pl.ksiazkakucharska","serial":42,"version":"test","code":11,"ref":"$ref","content":"$hash","app":{"ref":"$ref","info":"$hash"}}"""
        val signed = Signature.getInstance("SHA256withRSA").apply {
            initSign(key.private)
            update("CookbookChannel/v1\n".toByteArray())
            update(payload.toByteArray())
        }.sign()
        fun envelope(body:String) = JSONObject().put("payload",Base64.getEncoder().encodeToString(body.toByteArray()))
            .put("signature",Base64.getEncoder().encodeToString(signed)).toString()
        assertEquals(11,verifyChannel(envelope(payload),key.public).getInt("code"))
        assertTrue(runCatching { verifyChannel(envelope(payload.replace("11","12")),key.public) }.isFailure)
    }

    @Test fun templateCannotEscapeDirectory() {
        val index = JSONObject()
        fun entry() = JSONArray().put("a".repeat(64)).put(120)
        catalogNames.forEach { index.put(it,entry()) }
        assertEquals(4,parseIndex(index.toString()).size)
        index.put("steps/../../secret.jpg",entry())
        assertTrue(runCatching { parseIndex(index.toString()) }.isFailure)
    }

    @Test fun androidReassemblesExactBytesAndRejectsBrokenMedia() = runBlocking {
        val original = "AAphotoZZ".toByteArray()
        val info = JSONObject().put("spans",JSONArray("""[[2,"steps/test.jpg"]]""")).put("size",original.size).put("apk",original.hash())
        val source = mapOf("steps/test.jpg" to Asset("photo".toByteArray().hash(),5))
        suspend fun build(photo:String):ByteArray {
            val out=ByteArrayOutputStream()
            reconstruct(info,"AAZZ".toByteArray(),source,out) { _,_->photo.byteInputStream() }
            return out.toByteArray()
        }
        assertArrayEquals(original,build("photo"))
        assertTrue(runCatching { build("error") }.isFailure)
    }
}
