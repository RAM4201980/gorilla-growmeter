package tech.hcgt.growmeter

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.Writer
import java.io.Reader

class RecordStore(private val context: Context): SQLiteOpenHelper(context,"growmeter.db",null,1) {
    override fun onCreate(db: SQLiteDatabase) {
        val schema=context.assets.open("schema.sql").bufferedReader().use { it.readText() }
        schema.split(';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { db.execSQL(it) }
    }
    override fun onUpgrade(db: SQLiteDatabase,oldVersion: Int,newVersion: Int) {
        error("No migration from $oldVersion to $newVersion")
    }
    fun save(profile: String, space: String, kind: String, fields: ContentValues = ContentValues()) {
        val all=ContentValues(fields)
        all.put("profile",profile)
        all.put("space",space)
        all.put("kind",kind)
        all.put("created_ms",all.getAsLong("created_ms") ?: System.currentTimeMillis())
        writableDatabase.insertOrThrow("records",null,all)
    }
    fun savedMaps(profile:String,space:String):List<Pair<Long,Transparency.Snapshot>> =
        readableDatabase.rawQuery("SELECT created_ms,note FROM records WHERE profile=? AND space=? AND kind='note' AND note LIKE 'Map6|%' ORDER BY created_ms DESC,id DESC LIMIT 100",arrayOf(profile,space)).use { c ->
            buildList { while(c.moveToNext()) Transparency.decode(c.getString(1))?.let{add(c.getLong(0) to it)} }
        }
    fun recentLux(profile:String,space:String,factor:Double,sensor:String):List<Pair<Long,Double>> =
        readableDatabase.rawQuery("SELECT created_ms,lux FROM records WHERE profile=? AND space=? AND kind='lux' AND factor=? AND sensor=? ORDER BY created_ms DESC,id DESC LIMIT 12",arrayOf(profile,space,factor.toString(),sensor)).use { c ->
            buildList { while(c.moveToNext()) if(c.getDouble(1).isFinite())add(c.getLong(0) to c.getDouble(1)) }.reversed()
        }
    fun latest(profile: String,space: String): List<String> {
        return readableDatabase.query("records",
            arrayOf("kind","created_ms","lux","red","green","blue","kelvin","light_minutes","note","grid_index"),
            "profile=? AND space=?",arrayOf(profile,space),null,null,"created_ms DESC, id DESC","15").use { c ->
            buildList {
                while(c.moveToNext()){
                    val date=java.text.DateFormat.getDateTimeInstance().format(java.util.Date(c.getLong(1)))
                    val value=when(c.getString(0)) {
                        "lux","grid" -> "%.1f lx".format(c.getDouble(2)) +
                            (if(!c.isNull(9)) " · point ${c.getInt(9)+1}" else "")
                        "camera_rgb" -> "RGB ${c.getInt(3)}, ${c.getInt(4)}, ${c.getInt(5)}"
                        "reference_kelvin" -> "${c.getInt(6)} K (reference)"
                        "schedule" -> "${MeterMath.formatMinutes(c.getInt(7))} planned light"
                        else -> Transparency.decode(c.getString(8))?.summary() ?: c.getString(8)
                    }
                    add("${c.getString(0).replace('_',' ')} · $value\n$date")
                }
            }
        }
    }
    fun latestPlan(profile:String,space:String):PlantLight.Plan? =
        readableDatabase.query("records",arrayOf("on_minute","off_minute"),
            "profile=? AND space=? AND kind='schedule'",arrayOf(profile,space),null,null,"created_ms DESC, id DESC","1").use {
            if(it.moveToFirst())PlantLight.Plan(it.getInt(0),it.getInt(1)) else null
        }
    fun latestObserved(profile:String,space:String):Pair<String,Long>? =
        readableDatabase.query("records",arrayOf("kind","created_ms"),
            "profile=? AND space=? AND kind IN ('observed_on','observed_off')",arrayOf(profile,space),null,null,"created_ms DESC, id DESC","1").use {
            if(it.moveToFirst())it.getString(0) to it.getLong(1) else null
        }
    // A versioned journal entry preserves the v1 database and backup format during upgrades.
    fun latestPlantReference(profile:String,space:String):PlantLight.Reference? =
        readableDatabase.query("records",arrayOf("note"),
            "profile=? AND space=? AND kind='note' AND note LIKE ?",arrayOf(profile,space,PlantLight.REFERENCE_PREFIX+"%"),null,null,"created_ms DESC, id DESC").use {
            while(it.moveToNext()){PlantLight.decode(it.getString(0))?.let{reference->return@use reference}}
            null
        }
    fun latestFixtureSettings(profile:String,space:String,preset:String):FixtureControls.Settings? =
        readableDatabase.query("records",arrayOf("note"),
            "profile=? AND space=? AND kind='note' AND note LIKE ?",arrayOf(profile,space,FixtureControls.PREFIX+preset+" | %"),null,null,"created_ms DESC, id DESC").use {
            while(it.moveToNext()){FixtureControls.decode(it.getString(0))?.takeIf{settings->settings.preset==preset}?.let{settings->return@use settings}}
            null
        }
    fun latestTarget(profile:String,space:String):CanopyMath.Target? =
        readableDatabase.query("records",arrayOf("note"),
            "profile=? AND space=? AND kind='note' AND note LIKE ?",arrayOf(profile,space,CanopyMath.TARGET_PREFIX+"%"),null,null,"created_ms DESC, id DESC").use {
            while(it.moveToNext()){CanopyMath.decodeTarget(it.getString(0))?.let{target->return@use target}}
            null
        }
    fun lastRecordId():Long = readableDatabase.rawQuery("SELECT COALESCE(MAX(id),0) FROM records",null).use {
        if(it.moveToFirst())it.getLong(0) else 0L
    }
    fun gridPoints(profile:String,space:String,factor:Double,afterId:Long):Map<Int,Double> {
        return readableDatabase.query("records",arrayOf("grid_index","lux"),
            "profile=? AND space=? AND kind='grid' AND factor=? AND id>?",
            arrayOf(profile,space,factor.toString(),afterId.toString()),null,null,"created_ms DESC, id DESC").use { c ->
            buildMap { while(c.moveToNext()) {
                val index=c.getInt(0)
                if(index !in keys)put(index,c.getDouble(1))
            } }
        }
    }
    data class RestoreResult(val imported:Int,val skipped:Int)

    fun backup(writer:Writer) {
        val columns=RecordBackup.columns.toTypedArray()
        val encoded=readableDatabase.query("records",columns,null,null,null,null,"id ASC").use { c ->
            RecordBackup.encode(generateSequence {
                if(!c.moveToNext())null else columns.indices.map { i->if(c.isNull(i))null else c.getString(i) }
            })
        }
        writer.write(encoded)
    }

    /** Merge whole records without deleting/replacing history. Validate the entire file before writing. */
    fun restore(reader:Reader):RestoreResult {
        val rows=RecordBackup.decode(reader)
        val db=writableDatabase
        var imported=0;var skipped=0
        db.beginTransaction()
        try {
            rows.forEach { row ->
                val fields=RecordBackup.columns.zip(row)
                val predicates=fields.joinToString(" AND "){(key,value)->if(value==null)"$key IS NULL" else "$key=?"}
                val args=fields.mapNotNull{it.second}.toTypedArray()
                val present=db.query("records",arrayOf("id"),predicates,args,null,null,null,"1").use{it.moveToFirst()}
                if(present)skipped++
                else {
                    val values=ContentValues()
                    fields.forEach{(key,value)->
                        when {
                            value==null->values.putNull(key)
                            key in RecordBackup.realFields->values.put(key,value.toDouble())
                            key in RecordBackup.integerFields->values.put(key,value.toLong())
                            else->values.put(key,value)
                        }
                    }
                    db.insertOrThrow("records",null,values);imported++
                }
            }
            db.setTransactionSuccessful()
        }finally{db.endTransaction()}
        return RestoreResult(imported,skipped)
    }
    fun export(profile:String,space:String,writer:Writer)=exportRows("profile=? AND space=?",arrayOf(profile,space),writer)
    fun exportAll(writer:Writer)=exportRows(null,null,writer)
    private fun exportRows(selection:String?,args:Array<String>?,writer:Writer) {
        readableDatabase.query("records",null,selection,args,
            null,null,"created_ms ASC, id ASC").use { c ->
            writer.write(c.columnNames.joinToString(","){MeterMath.csv(it)}+"\n")
            while(c.moveToNext()) {
                writer.write((0 until c.columnCount).joinToString(","){
                    MeterMath.csv(if(c.isNull(it)) null else c.getString(it))
                }+"\n")
            }
        }
    }
}
