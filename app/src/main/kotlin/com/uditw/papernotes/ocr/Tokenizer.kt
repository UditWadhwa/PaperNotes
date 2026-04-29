package com.uditw.papernotes.ocr

import org.json.JSONObject

/**
 * Minimal BPE detokenizer for HuggingFace `tokenizer.json`. Handles `decode` only —
 * we never run encode on-device. Keeps to org.json so we don't pull in the
 * native HuggingFace tokenizers binding.
 *
 * Implementation notes (TrOCR family):
 *   - Vocabulary lives at `model.vocab`: { token: id } — invert it to id -> token.
 *   - Special tokens are listed under `added_tokens` and via `model.unk_token` etc.
 *   - GPT2/RoBERTa-style byte-level: `Ġ` represents leading space; `Ċ` newline.
 *   - BOS / EOS / PAD ids may live under top-level `special_tokens_map` (HF) or under
 *     `model.bos_token_id` (some exports). We look in both.
 */
class Tokenizer private constructor(
    val bosId: Int,
    val eosId: Int,
    val padId: Int,
    private val idToToken: Array<String?>,
    private val byteDecoder: Map<Char, Int>
) {

    fun decode(ids: List<Int>): String {
        val sb = StringBuilder()
        for (id in ids) {
            if (id == bosId || id == eosId || id == padId) continue
            val tok = idToToken.getOrNull(id) ?: continue
            sb.append(tok)
        }
        // Reverse byte-level encoding.
        val bytes = ByteArray(sb.length)
        var n = 0
        for (c in sb) {
            val b = byteDecoder[c]
            if (b != null) {
                bytes[n++] = b.toByte()
            } else {
                // Unknown char — skip rather than corrupt UTF-8 stream.
            }
        }
        return String(bytes, 0, n, Charsets.UTF_8).trim()
    }

    companion object {

        fun load(json: ByteArray): Tokenizer {
            val root = JSONObject(String(json, Charsets.UTF_8))
            val model = root.getJSONObject("model")
            val vocab = model.getJSONObject("vocab")
            val maxId = run {
                var m = -1
                val it = vocab.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    val v = vocab.getInt(k)
                    if (v > m) m = v
                }
                m
            }

            val idToToken = arrayOfNulls<String>(maxId + 1)
            val it = vocab.keys()
            while (it.hasNext()) {
                val k = it.next()
                val v = vocab.getInt(k)
                idToToken[v] = k
            }

            // Added/special tokens may not appear in `model.vocab`.
            if (root.has("added_tokens")) {
                val arr = root.getJSONArray("added_tokens")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.getInt("id")
                    val content = obj.getString("content")
                    if (id < idToToken.size) {
                        idToToken[id] = content
                    } else {
                        // grow
                        val grown = arrayOfNulls<String>(id + 1)
                        System.arraycopy(idToToken, 0, grown, 0, idToToken.size)
                        grown[id] = content
                        // careful — but arrays are val; so build a new object
                        return rebuild(grown, idToToken, root)
                    }
                }
            }

            return finalize(idToToken, root)
        }

        private fun rebuild(grown: Array<String?>, original: Array<String?>, root: JSONObject): Tokenizer {
            // Repopulate from `added_tokens` with the grown array
            val arr = root.getJSONArray("added_tokens")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                grown[obj.getInt("id")] = obj.getString("content")
            }
            return finalize(grown, root)
        }

        private fun finalize(idToToken: Array<String?>, root: JSONObject): Tokenizer {
            val model = root.getJSONObject("model")
            // BOS / EOS / PAD discovery — try multiple shapes.
            fun lookupSpecial(name: String, defaultLiteral: String): Int {
                if (model.has("${name}_token_id")) return model.getInt("${name}_token_id")
                if (root.has("added_tokens")) {
                    val arr = root.getJSONArray("added_tokens")
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        if (obj.optString("content") == defaultLiteral) return obj.getInt("id")
                    }
                }
                // Final fallback — search by literal in the inverse map.
                for (i in idToToken.indices) if (idToToken[i] == defaultLiteral) return i
                return -1
            }

            val bos = lookupSpecial("bos", "<s>")
            val eos = lookupSpecial("eos", "</s>")
            val pad = lookupSpecial("pad", "<pad>")

            return Tokenizer(
                bosId = bos,
                eosId = eos,
                padId = pad,
                idToToken = idToToken,
                byteDecoder = buildByteDecoder()
            )
        }

        /** GPT-2 byte-level encoding, inverted. */
        private fun buildByteDecoder(): Map<Char, Int> {
            val printable = mutableListOf<Int>()
            for (i in 33..126) printable += i
            for (i in 161..172) printable += i
            for (i in 174..255) printable += i
            val cs = printable.toMutableList()
            var n = 0
            for (b in 0..255) {
                if (b !in printable) {
                    printable.add(b)
                    cs.add(256 + n)
                    n++
                }
            }
            val map = HashMap<Char, Int>(printable.size)
            for (i in printable.indices) {
                map[cs[i].toChar()] = printable[i]
            }
            return map
        }
    }
}
