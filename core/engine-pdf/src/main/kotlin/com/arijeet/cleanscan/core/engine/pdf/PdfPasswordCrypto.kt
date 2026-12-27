package com.arijeet.cleanscan.core.engine.pdf

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.min

/**
 * Pure Kotlin PDF 1.4 Standard Security Handler (V=2, R=3, 128-bit RC4) for offline
 * Lock/Unlock PDF with Password, plus ISO 19005-1 PDF/A-1b XMP metadata packet builder.
 * Zero external dependencies and zero network usage.
 */
internal object PdfPasswordCrypto {

    private val PADDING = byteArrayOf(
        0x28, 0xBF.toByte(), 0x4E, 0x5E, 0x4E, 0x75, 0x8A.toByte(), 0x41,
        0x64, 0x00, 0x4E, 0x56, 0xFF.toByte(), 0xFA.toByte(), 0x01, 0x08,
        0x2E, 0x2E, 0x00, 0xB6.toByte(), 0xD0.toByte(), 0x68, 0x3E, 0x80.toByte(),
        0x2F, 0x0C, 0xA9.toByte(), 0xFE.toByte(), 0x64, 0x53, 0x69, 0x7A,
    )

    private const val PERMISSIONS_P = -4 // Print + Copy + Modify allowed once unlocked

    /**
     * Encrypts a standard unencrypted PDF (such as Android PdfDocument output) with a user password
     * using PDF Standard Security Handler (V=2, R=3, 128-bit RC4).
     */
    fun encryptPdfBytes(rawPdf: ByteArray, userPassword: String): ByteArray {
        require(userPassword.isNotEmpty()) { "Password must not be empty" }
        val text = String(rawPdf, StandardCharsets.ISO_8859_1)
        if ("/Encrypt" in text) {
            throw IllegalStateException("PDF is already password-protected")
        }

        val fileId = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val ownerEntry = computeOwnerEntry(userPassword, userPassword)
        val fileKey = computeEncryptionKey(userPassword, ownerEntry, PERMISSIONS_P, fileId)
        val userEntry = computeUserEntry(fileKey, fileId)

        // Parse top-level indirect objects: "<num> <gen> obj ... endobj"
        val objRegex = Regex("""(\d+)\s+(\d+)\s+obj\b([\s\S]*?)endobj""")
        val matches = objRegex.findAll(text).toList()
        require(matches.isNotEmpty()) { "Unable to parse PDF objects for encryption" }

        val maxObjNum = matches.maxOf { it.groupValues[1].toInt() }
        val encryptObjNum = maxObjNum + 1

        val out = ByteArrayOutputStream()
        val offsets = LinkedHashMap<Int, Int>()

        fun writeAscii(s: String) = out.write(s.toByteArray(StandardCharsets.ISO_8859_1))

        writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")

        for (m in matches) {
            val objNum = m.groupValues[1].toInt()
            val genNum = m.groupValues[2].toInt()
            val bodyStart = m.groups[3]!!.range.first
            val bodyEnd = m.groups[3]!!.range.last + 1
            val bodyBytes = rawPdf.copyOfRange(bodyStart, bodyEnd)
            val objKey = computeObjectKey(fileKey, objNum, genNum)

            offsets[objNum] = out.size()
            writeAscii("$objNum $genNum obj")
            out.write(encryptObjectBody(bodyBytes, objKey))
            writeAscii("endobj\n")
        }

        // Write /Encrypt dictionary object (never encrypted itself)
        offsets[encryptObjNum] = out.size()
        writeAscii(
            "$encryptObjNum 0 obj\n" +
                "<< /Filter /Standard /V 2 /R 3 /Length 128 /P $PERMISSIONS_P " +
                "/O <${ownerEntry.toHex()}> /U <${userEntry.toHex()}> >>\n" +
                "endobj\n",
        )

        // Extract /Root and /Info refs from original trailer
        val rootRef = Regex("""/Root\s+(\d+\s+\d+\s+R)""").find(text)?.groupValues?.get(1)
            ?: throw IllegalStateException("Missing /Root catalog in PDF")
        val infoRef = Regex("""/Info\s+(\d+\s+\d+\s+R)""").find(text)?.groupValues?.get(1)

        // Build clean xref table
        val xrefOffset = out.size()
        val totalObjs = encryptObjNum + 1
        writeAscii("xref\n0 $totalObjs\n")
        writeAscii("0000000000 65535 f \n")
        for (i in 1..encryptObjNum) {
            val off = offsets[i]
            if (off != null) {
                writeAscii(String.format("%010d 00000 n \n", off))
            } else {
                writeAscii("0000000000 65535 f \n")
            }
        }

        val idHex = fileId.toHex()
        val infoPart = if (infoRef != null) " /Info $infoRef" else ""
        writeAscii(
            "trailer\n" +
                "<< /Size $totalObjs /Root $rootRef$infoPart /Encrypt $encryptObjNum 0 R /ID [<$idHex><$idHex>] >>\n" +
                "startxref\n$xrefOffset\n%%EOF\n",
        )
        return out.toByteArray()
    }

    /**
     * Unlocks a Standard Security Handler (V=1/2, R=2/3, RC4) password-protected PDF given the known password.
     */
    fun decryptPdfBytes(encryptedPdf: ByteArray, password: String): ByteArray {
        val text = String(encryptedPdf, StandardCharsets.ISO_8859_1)
        val encryptRefMatch = Regex("""/Encrypt\s+(\d+)\s+\d+\s+R""").find(text)
            ?: throw IllegalStateException("This PDF is not password-protected")
        val encryptObjNum = encryptRefMatch.groupValues[1].toInt()

        val objRegex = Regex("""(\d+)\s+(\d+)\s+obj\b([\s\S]*?)endobj""")
        val matches = objRegex.findAll(text).toList()
        val encObj = matches.firstOrNull { it.groupValues[1].toInt() == encryptObjNum }
            ?: throw IllegalStateException("Unable to read PDF /Encrypt dictionary")
        val encDict = encObj.groupValues[3]

        val v = Regex("""/V\s+(\d+)""").find(encDict)?.groupValues?.get(1)?.toIntOrNull() ?: 2
        val r = Regex("""/R\s+(\d+)""").find(encDict)?.groupValues?.get(1)?.toIntOrNull() ?: 3
        if (v > 2 || r > 3) {
            throw IllegalStateException("Only standard RC4 PDF encryption (V1-V2) is supported offline")
        }
        val pVal = Regex("""/P\s+(-?\d+)""").find(encDict)?.groupValues?.get(1)?.toIntOrNull() ?: PERMISSIONS_P
        val oBytes = extractPdfByteString(encDict, "/O")
            ?: throw IllegalStateException("Missing /O entry in /Encrypt dictionary")
        val uBytes = extractPdfByteString(encDict, "/U")
            ?: throw IllegalStateException("Missing /U entry in /Encrypt dictionary")
        val idHex = Regex("""/ID\s*\[\s*<([0-9A-Fa-f]+)>""").find(text)?.groupValues?.get(1)
            ?: throw IllegalStateException("Missing /ID entry in PDF trailer")
        val fileId = idHex.hexToBytes()

        val fileKey = computeEncryptionKey(password, oBytes, pVal, fileId)
        val expectedU = computeUserEntry(fileKey, fileId)
        val matchPrefix = expectedU.copyOfRange(0, 16).contentEquals(uBytes.copyOfRange(0, min(16, uBytes.size)))
        if (!matchPrefix) {
            throw IllegalArgumentException("Incorrect PDF password")
        }

        val out = ByteArrayOutputStream()
        val offsets = LinkedHashMap<Int, Int>()
        fun writeAscii(s: String) = out.write(s.toByteArray(StandardCharsets.ISO_8859_1))

        writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")
        for (m in matches) {
            val objNum = m.groupValues[1].toInt()
            if (objNum == encryptObjNum) continue
            val genNum = m.groupValues[2].toInt()
            val bodyStart = m.groups[3]!!.range.first
            val bodyEnd = m.groups[3]!!.range.last + 1
            val bodyBytes = encryptedPdf.copyOfRange(bodyStart, bodyEnd)
            val objKey = computeObjectKey(fileKey, objNum, genNum)

            offsets[objNum] = out.size()
            writeAscii("$objNum $genNum obj")
            // RC4 is symmetric: applying the exact same transform decrypts streams & strings
            out.write(encryptObjectBody(bodyBytes, objKey))
            writeAscii("endobj\n")
        }

        val rootRef = Regex("""/Root\s+(\d+\s+\d+\s+R)""").find(text)?.groupValues?.get(1)
            ?: throw IllegalStateException("Missing /Root catalog in PDF")
        val infoRef = Regex("""/Info\s+(\d+\s+\d+\s+R)""").find(text)?.groupValues?.get(1)
        val maxObj = offsets.keys.maxOrNull() ?: 1
        val xrefOffset = out.size()
        val totalObjs = maxObj + 1
        writeAscii("xref\n0 $totalObjs\n")
        writeAscii("0000000000 65535 f \n")
        for (i in 1..maxObj) {
            val off = offsets[i]
            if (off != null) {
                writeAscii(String.format("%010d 00000 n \n", off))
            } else {
                writeAscii("0000000000 65535 f \n")
            }
        }
        val infoPart = if (infoRef != null) " /Info $infoRef" else ""
        writeAscii(
            "trailer\n" +
                "<< /Size $totalObjs /Root $rootRef$infoPart >>\n" +
                "startxref\n$xrefOffset\n%%EOF\n",
        )
        return out.toByteArray()
    }

    /**
     * Injects an ISO 19005-1 PDF/A-1b XMP metadata stream into a flattened sRGB PDF.
     */
    fun injectPdfA1bMetadata(rawPdf: ByteArray): ByteArray {
        val text = String(rawPdf, StandardCharsets.ISO_8859_1)
        val objRegex = Regex("""(\d+)\s+(\d+)\s+obj\b([\s\S]*?)endobj""")
        val matches = objRegex.findAll(text).toList()
        if (matches.isEmpty()) return rawPdf

        val rootRefMatch = Regex("""/Root\s+(\d+)\s+(\d+)\s+R""").find(text) ?: return rawPdf
        val rootObjNum = rootRefMatch.groupValues[1].toInt()
        val maxObjNum = matches.maxOf { it.groupValues[1].toInt() }
        val xmpObjNum = maxObjNum + 1

        val xmpPacket = """<?xpacket begin="" id="W5M0MpCehiHzreSzNTczkc9d"?>
<x:xmpmeta xmlns:x="adobe:ns:meta/">
 <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
  <rdf:Description rdf:about="" xmlns:pdfaid="http://www.aiim.org/pdfa/ns/id/">
   <pdfaid:part>1</pdfaid:part>
   <pdfaid:conformance>B</pdfaid:conformance>
  </rdf:Description>
  <rdf:Description rdf:about="" xmlns:dc="http://purl.org/dc/elements/1.1/">
   <dc:format>application/pdf</dc:format>
  </rdf:Description>
 </rdf:RDF>
</x:xmpmeta>
<?xpacket end="w"?>"""
        val xmpBytes = xmpPacket.toByteArray(StandardCharsets.UTF_8)

        val out = ByteArrayOutputStream()
        val offsets = LinkedHashMap<Int, Int>()
        fun writeAscii(s: String) = out.write(s.toByteArray(StandardCharsets.ISO_8859_1))

        writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")
        for (m in matches) {
            val objNum = m.groupValues[1].toInt()
            val genNum = m.groupValues[2].toInt()
            val bodyStart = m.groups[3]!!.range.first
            val bodyEnd = m.groups[3]!!.range.last + 1
            offsets[objNum] = out.size()
            writeAscii("$objNum $genNum obj")
            if (objNum == rootObjNum) {
                val origBody = String(rawPdf, bodyStart, bodyEnd - bodyStart, StandardCharsets.ISO_8859_1)
                val injected = origBody.replaceFirst(">>", " /Metadata $xmpObjNum 0 R >>")
                writeAscii(injected)
            } else {
                out.write(rawPdf, bodyStart, bodyEnd - bodyStart)
            }
            writeAscii("endobj\n")
        }

        offsets[xmpObjNum] = out.size()
        writeAscii("$xmpObjNum 0 obj\n<< /Type /Metadata /Subtype /XML /Length ${xmpBytes.size} >>\nstream\n")
        out.write(xmpBytes)
        writeAscii("\nendstream\nendobj\n")

        val xrefOffset = out.size()
        val totalObjs = xmpObjNum + 1
        writeAscii("xref\n0 $totalObjs\n")
        writeAscii("0000000000 65535 f \n")
        for (i in 1..xmpObjNum) {
            val off = offsets[i]
            if (off != null) {
                writeAscii(String.format("%010d 00000 n \n", off))
            } else {
                writeAscii("0000000000 65535 f \n")
            }
        }
        val idHex = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        writeAscii(
            "trailer\n" +
                "<< /Size $totalObjs /Root $rootObjNum 0 R /ID [<$idHex><$idHex>] >>\n" +
                "startxref\n$xrefOffset\n%%EOF\n",
        )
        return out.toByteArray()
    }

    private fun encryptObjectBody(body: ByteArray, objKey: ByteArray): ByteArray {
        val streamMarker = "stream".toByteArray(StandardCharsets.ISO_8859_1)
        val endStreamMarker = "endstream".toByteArray(StandardCharsets.ISO_8859_1)
        val sIdx = indexOfBytes(body, streamMarker, 0)
        if (sIdx < 0) return body
        var dataStart = sIdx + streamMarker.size
        if (dataStart < body.size && body[dataStart] == '\r'.code.toByte()) dataStart++
        if (dataStart < body.size && body[dataStart] == '\n'.code.toByte()) dataStart++
        val eIdx = indexOfBytes(body, endStreamMarker, dataStart)
        if (eIdx < 0) return body
        var dataEnd = eIdx
        if (dataEnd > dataStart && body[dataEnd - 1] == '\n'.code.toByte()) dataEnd--
        if (dataEnd > dataStart && body[dataEnd - 1] == '\r'.code.toByte()) dataEnd--

        val out = ByteArrayOutputStream(body.size)
        out.write(body, 0, dataStart)
        val encryptedStream = rc4(objKey, body.copyOfRange(dataStart, dataEnd))
        out.write(encryptedStream)
        out.write(body, dataEnd, body.size - dataEnd)
        return out.toByteArray()
    }

    private fun padPassword(pwd: String): ByteArray {
        val raw = pwd.toByteArray(StandardCharsets.ISO_8859_1)
        val out = ByteArray(32)
        val copyLen = min(raw.size, 32)
        System.arraycopy(raw, 0, out, 0, copyLen)
        if (copyLen < 32) {
            System.arraycopy(PADDING, 0, out, copyLen, 32 - copyLen)
        }
        return out
    }

    private fun computeOwnerEntry(ownerPwd: String, userPwd: String): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        var hash = md5.digest(padPassword(ownerPwd.ifEmpty { userPwd }))
        repeat(50) { hash = md5.digest(hash) }
        val key = hash.copyOfRange(0, 16)
        var data = padPassword(userPwd)
        for (i in 0 until 20) {
            val iterKey = ByteArray(16) { idx -> (key[idx].toInt() xor i).toByte() }
            data = rc4(iterKey, data)
        }
        return data
    }

    private fun computeEncryptionKey(userPwd: String, ownerEntry: ByteArray, p: Int, fileId: ByteArray): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        md5.update(padPassword(userPwd))
        md5.update(ownerEntry)
        md5.update(byteArrayOf(
            (p and 0xFF).toByte(),
            ((p ushr 8) and 0xFF).toByte(),
            ((p ushr 16) and 0xFF).toByte(),
            ((p ushr 24) and 0xFF).toByte(),
        ))
        md5.update(fileId)
        var hash = md5.digest()
        repeat(50) { hash = md5.digest(hash.copyOfRange(0, 16)) }
        return hash.copyOfRange(0, 16)
    }

    private fun computeUserEntry(fileKey: ByteArray, fileId: ByteArray): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        md5.update(PADDING)
        md5.update(fileId)
        var data = md5.digest()
        for (i in 0 until 20) {
            val iterKey = ByteArray(16) { idx -> (fileKey[idx].toInt() xor i).toByte() }
            data = rc4(iterKey, data)
        }
        return data + ByteArray(16) // 32 bytes total
    }

    private fun computeObjectKey(fileKey: ByteArray, objNum: Int, genNum: Int): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        md5.update(fileKey)
        md5.update(byteArrayOf(
            (objNum and 0xFF).toByte(),
            ((objNum ushr 8) and 0xFF).toByte(),
            ((objNum ushr 16) and 0xFF).toByte(),
            (genNum and 0xFF).toByte(),
            ((genNum ushr 8) and 0xFF).toByte(),
        ))
        return md5.digest().copyOfRange(0, 16)
    }

    private fun rc4(key: ByteArray, data: ByteArray): ByteArray {
        val s = IntArray(256) { it }
        var j = 0
        for (i in 0 until 256) {
            j = (j + s[i] + (key[i % key.size].toInt() and 0xFF)) and 0xFF
            val tmp = s[i]
            s[i] = s[j]
            s[j] = tmp
        }
        val out = ByteArray(data.size)
        var i = 0
        j = 0
        for (k in data.indices) {
            i = (i + 1) and 0xFF
            j = (j + s[i]) and 0xFF
            val tmp = s[i]
            s[i] = s[j]
            s[j] = tmp
            val rnd = s[(s[i] + s[j]) and 0xFF]
            out[k] = (data[k].toInt() xor rnd).toByte()
        }
        return out
    }

    private fun extractPdfByteString(dict: String, key: String): ByteArray? {
        val hexMatch = Regex("""$key\s*<([0-9A-Fa-f\s]+)>""").find(dict)
        if (hexMatch != null) {
            return hexMatch.groupValues[1].replace(Regex("""\s+"""), "").hexToBytes()
        }
        val litMatch = Regex("""$key\s*\(([^)]*)\)""").find(dict)
        if (litMatch != null) {
            return litMatch.groupValues[1].toByteArray(StandardCharsets.ISO_8859_1)
        }
        return null
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, fromIndex: Int): Int {
        outer@ for (i in fromIndex..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        val clean = if (length % 2 == 1) "${this}0" else this
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
