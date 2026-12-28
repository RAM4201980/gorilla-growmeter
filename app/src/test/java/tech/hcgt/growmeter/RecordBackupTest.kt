package tech.hcgt.growmeter

import java.io.StringReader
import org.junit.Assert.*
import org.junit.Test

class RecordBackupTest {
    private fun row(vararg changes:Pair<String,String?>):List<String?> {
        val data=mutableMapOf<String,String?>("profile" to "Room A","space" to "Closet","kind" to "note",
            "created_ms" to "123","note" to "A note\nwith tab\tand é 🍃")
        changes.forEach{data[it.first]=it.second}
        return RecordBackup.columns.map{data[it]}
    }
    private fun fails(block:()->Unit){try{block();fail("Expected rejection")}catch(_:IllegalArgumentException){}}
    @Test fun roundTripUnicodeNullAndNewline(){
        val rows=listOf(row(), row("profile" to "Room B","note" to ""))
        val encoded=RecordBackup.encode(rows.asSequence())
        assertTrue(encoded.startsWith(RecordBackup.HEADER))
        assertEquals(rows,RecordBackup.decode(StringReader(encoded)))
    }
    @Test fun roundTripValidMeasurementAndZero(){
        val value=row("kind" to "lux","raw_lux" to "0","lux" to "0","factor" to "1.0","sensor" to "fixture")
        assertEquals(listOf(value),RecordBackup.decode(StringReader(RecordBackup.encode(sequenceOf(value)))))
    }
    @Test fun rejectsWrongHeaderAndMalformedRow(){
        fails{RecordBackup.decode(StringReader("fake\n"))}
        fails{RecordBackup.decode(StringReader(RecordBackup.HEADER+"\ninvalid\n"))}
    }
    @Test fun rejectsUnknownKindsAndBadNumbers(){
        fails{RecordBackup.validate(row("kind" to "unsupported"))}
        fails{RecordBackup.validate(row("raw_lux" to "NaN"))}
        fails{RecordBackup.validate(row("created_ms" to "-1"))}
    }
    @Test fun rejectsHexadecimalFloatInPortableRecords(){
        // Java parses this as 1.0, while SQLite's bound text is not a decimal REAL.
        fails{RecordBackup.validate(row("kind" to "lux","raw_lux" to "0x1.0p0","lux" to "1","factor" to "1","sensor" to "fixture"))}
    }
    @Test fun rejectsJavaFloatSuffixInPortableRecords(){
        fails{RecordBackup.validate(row("kind" to "lux","raw_lux" to "1","lux" to "1.0f","factor" to "1","sensor" to "fixture"))}
    }
    @Test fun decimalScientificNotationRemainsPortable(){
        val r=row("kind" to "lux","raw_lux" to "1.25E4","lux" to "1.25e4","factor" to "1.0","sensor" to "fixture")
        assertEquals(listOf(r),RecordBackup.decode(StringReader(RecordBackup.encode(sequenceOf(r)))))
    }
    @Test fun enforcesRequiredFields(){
        fails{RecordBackup.validate(row("kind" to "lux"))}
        fails{RecordBackup.validate(row("profile" to null))}
        fails{RecordBackup.validate(row("note" to null))}
    }
    @Test fun validatesScheduleAndGrid(){
        RecordBackup.validate(row("kind" to "schedule","on_minute" to "1320","off_minute" to "360","light_minutes" to "480"))
        fails{RecordBackup.validate(row("kind" to "schedule","on_minute" to "1320","off_minute" to "360","light_minutes" to "12"))}
        fails{RecordBackup.validate(row("grid_index" to "9"))}
    }
    @Test fun sizeAndRowLimits(){
        fails{RecordBackup.decode(StringReader("x".repeat(RecordBackup.MAX_CHARS+1)))}
        fails{RecordBackup.encode(generateSequence{row("note" to "")}.take(RecordBackup.MAX_ROWS+1))}
    }
    @Test fun emptyBackupIsValid(){
        assertTrue(RecordBackup.decode(StringReader(RecordBackup.encode(emptySequence()))).isEmpty())
    }
}
