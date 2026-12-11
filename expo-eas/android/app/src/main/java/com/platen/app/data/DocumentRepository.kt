package com.platen.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/** Stores each sheet as a small JSON file (text + stamp coordinates) in app-private storage. */
class DocumentRepository(context: Context) {

    private val dir = File(context.applicationContext.filesDir, "documents").apply { mkdirs() }

    suspend fun list(): List<PlatenDocument> = withContext(Dispatchers.IO) {
        dir.listFiles { f -> f.extension == "json" }
            .orEmpty()
            .mapNotNull { f -> runCatching { PlatenDocument.fromJson(JSONObject(f.readText())) }.getOrNull() }
            .sortedByDescending { it.updatedAt }
    }

    suspend fun load(id: String): PlatenDocument? = withContext(Dispatchers.IO) {
        val f = File(dir, "$id.json")
        if (!f.exists()) null else runCatching { PlatenDocument.fromJson(JSONObject(f.readText())) }.getOrNull()
    }

    suspend fun save(doc: PlatenDocument) = withContext(Dispatchers.IO) {
        val tmp = File(dir, "${doc.id}.json.tmp")
        tmp.writeText(doc.toJson().toString())
        val target = File(dir, "${doc.id}.json")
        if (!tmp.renameTo(target)) {
            target.writeText(doc.toJson().toString())
            tmp.delete()
        }
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        File(dir, "$id.json").delete()
    }
}
