import sqlite3, unittest, re
from pathlib import Path
SCHEMA=Path(__file__).resolve().parents[1]/"app/src/main/assets/schema.sql"
class StorageTests(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(":memory:")
        self.db.executescript(SCHEMA.read_text())
    def tearDown(self): self.db.close()
    def insert(self,kind,**fields):
        values={"profile":"Room A","space":"Closet","kind":kind,"created_ms":15}
        values.update(fields)
        columns=",".join(values)
        return self.db.execute(f"INSERT INTO records({columns}) VALUES ({','.join('?' for _ in values)})",tuple(values.values()))
    def test_lux(self): self.insert("lux",raw_lux=12.5,lux=15,factor=1.2,sensor="fixture")
    def test_missing_lux(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("lux",lux=1)
    def test_negative_lux(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("lux",raw_lux=-1,lux=1,factor=1,sensor="fixture")
    def test_factor_range(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("lux",raw_lux=1,lux=1,factor=20,sensor="fixture")
    def test_grid(self): self.insert("grid",raw_lux=1,lux=1,factor=1,sensor="fixture",grid_index=8)
    def test_grid_bounds(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("grid",raw_lux=1,lux=1,factor=1,sensor="fixture",grid_index=9)
    def test_camera(self): self.insert("camera_rgb",red=12,green=100,blue=255)
    def test_rgb_bounds(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("camera_rgb",red=256,green=100,blue=0)
    def test_external_kelvin(self): self.insert("reference_kelvin",kelvin=5200)
    def test_kelvin_requires_value(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("reference_kelvin")
    def test_schedule(self): self.insert("schedule",on_minute=1320,off_minute=360,light_minutes=480)
    def test_schedule_same_time(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("schedule",on_minute=360,off_minute=360,light_minutes=480)
    def test_schedule_consistency(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("schedule",on_minute=1320,off_minute=360,light_minutes=12)
    def test_profile_filtering(self):
        self.insert("note",note="A")
        self.insert("note",profile="Room B",note="B")
        actual=self.db.execute("SELECT note FROM records WHERE profile=? AND space=?",("Room A","Closet")).fetchall()
        self.assertEqual(actual,[("A",)])
    def test_sql_text_as_data(self):
        self.insert("note",note="'); DROP TABLE records;--")
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM records").fetchone()[0],1)
    def test_invalid_kind(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("fake")
    def test_empty_profile(self):
        with self.assertRaises(sqlite3.IntegrityError): self.insert("note",profile="")
    def test_grid_snapshot_latest_point_and_profile_isolation(self):
        for profile, factor, point, raw in [
                ("Room A",1,0,10),("Room A",1,0,20),
                ("Room A",2,1,30),("Room B",1,2,40)]:
            self.insert("grid",profile=profile,raw_lux=raw,lux=raw*factor,factor=factor,sensor="fixture",grid_index=point)
        rows=self.db.execute("SELECT grid_index,lux FROM records WHERE profile=? AND space=? AND kind='grid' AND factor=? AND id>? ORDER BY id DESC",
                             ("Room A","Closet","1.0","0")).fetchall()
        result={}
        for point,lux in rows: result.setdefault(point,lux)
        self.assertEqual(result,{0:20.0})
    def test_restoring_old_grid_record_does_not_replace_newer_measurement(self):
        # Android's runtime isn't present: extract the actual SQL selection/order
        # from RecordStore.gridPoints and execute it on the shipped schema in SQLite.
        store=SCHEMA.parent.parent / "java/tech/hcgt/growmeter/RecordStore.kt"
        section=store.read_text().split("fun gridPoints(",1)[1].split("data class RestoreResult",1)[0]
        order=re.search(r'null,null,"([^"]+)"\).use',section).group(1)
        where=re.search(r'"(profile=\? AND space=\? AND kind=.*?)"',section).group(1)
        self.insert("grid",created_ms=200,raw_lux=200,lux=200,factor=1,sensor="fixture",grid_index=0)
        # A backup restore inserts older records later, so their row ids are higher.
        self.insert("grid",created_ms=100,raw_lux=50,lux=50,factor=1,sensor="fixture",grid_index=0)
        self.insert("grid",created_ms=200,raw_lux=250,lux=250,factor=1,sensor="fixture",grid_index=1)
        self.insert("grid",created_ms=200,raw_lux=300,lux=300,factor=1,sensor="fixture",grid_index=1)
        rows=self.db.execute(f"SELECT grid_index,lux FROM records WHERE {where} ORDER BY {order}",
                             ("Room A","Closet","1.0","0")).fetchall()
        result={}
        for point,lux in rows: result.setdefault(point,lux)
        self.assertEqual(result,{0:200.0,1:300.0})
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM records").fetchone()[0],4)
    def test_grid_clear_watermark_keeps_history(self):
        self.insert("grid",raw_lux=10,lux=10,factor=1,sensor="fixture",grid_index=0)
        marker=self.db.execute("SELECT COALESCE(MAX(id),0) FROM records").fetchone()[0]
        self.insert("grid",raw_lux=20,lux=20,factor=1,sensor="fixture",grid_index=1)
        rows=self.db.execute("SELECT grid_index,lux FROM records WHERE profile=? AND space=? AND kind='grid' AND factor=? AND id>? ORDER BY id DESC",
                             ("Room A","Closet","1.0",str(marker))).fetchall()
        self.assertEqual(rows,[(1,20.0)])
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM records").fetchone()[0],2)
    def test_restore_matching_numeric_and_nullable_values(self):
        self.insert("lux",raw_lux=12.5,lux=15,factor=1.2,sensor="fixture",note="note")
        actual=self.db.execute("SELECT id FROM records WHERE profile=? AND space=? AND kind=? AND created_ms=? AND raw_lux=? AND lux=? AND factor=? AND sensor=? AND grid_index IS NULL AND note=?",
                               ("Room A","Closet","lux","15","12.5","15.0","1.2","fixture","note")).fetchall()
        self.assertEqual(len(actual),1)
    def test_restore_transaction_rolls_back_invalid_row(self):
        self.db.commit()
        with self.assertRaises(sqlite3.IntegrityError):
            with self.db:
                self.insert("note",note="new")
                self.insert("lux",raw_lux=-1,lux=1,factor=1,sensor="fixture")
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM records").fetchone()[0],0)
    def test_latest_plan_is_scoped_and_deterministic(self):
        self.insert("schedule",created_ms=10,on_minute=420,off_minute=1140,light_minutes=720)
        self.insert("schedule",created_ms=20,on_minute=1080,off_minute=360,light_minutes=720)
        self.insert("schedule",created_ms=20,on_minute=1320,off_minute=360,light_minutes=480)
        self.insert("schedule",profile="Room B",created_ms=40,on_minute=420,off_minute=1140,light_minutes=720)
        self.insert("schedule",space="Greenhouse",created_ms=40,on_minute=420,off_minute=1140,light_minutes=720)
        query="SELECT on_minute,off_minute FROM records WHERE profile=? AND space=? AND kind='schedule' ORDER BY created_ms DESC,id DESC LIMIT 1"
        self.assertEqual(self.db.execute(query,("Room A","Closet")).fetchone(),(1320,360))
        self.assertIsNone(self.db.execute(query,("Room C","Closet")).fetchone())
    def test_reference_note_scoped_and_compatible_with_original_schema(self):
        a="Plant light reference v1 | Flowering | Red + blue LED | Fixture specifications | — | 25.0 | 0.0 | 75.0"
        b="Plant light reference v1 | Vegetative | Unknown | No external data | — | — | — | —"
        self.insert("note",created_ms=10,note=a)
        self.insert("note",created_ms=20,note="ordinary note")
        self.insert("note",profile="Room B",created_ms=30,note=b)
        query="SELECT note FROM records WHERE profile=? AND space=? AND kind='note' AND note LIKE ? ORDER BY created_ms DESC,id DESC"
        self.assertEqual(self.db.execute(query,("Room A","Closet","Plant light reference v1 | %")).fetchall(),[(a,)])
    def test_manual_observation_distinct_from_schedule(self):
        self.insert("observed_on",created_ms=10)
        self.insert("observed_off",created_ms=20)
        self.insert("schedule",created_ms=30,on_minute=420,off_minute=1140,light_minutes=720)
        self.insert("observed_on",profile="Room B",created_ms=40)
        query="SELECT kind,created_ms FROM records WHERE profile=? AND space=? AND kind IN ('observed_on','observed_off') ORDER BY created_ms DESC,id DESC LIMIT 1"
        self.assertEqual(self.db.execute(query,("Room A","Closet")).fetchone(),("observed_off",20))
    def test_fixture_presets_are_scoped_to_stage_and_space(self):
        a="Fixture control plan v1 | Vegetative | 70 | 25 | 40 | — | — | —"
        b="Fixture control plan v1 | Vegetative | 90 | 0 | 100 | — | — | —"
        c="Fixture control plan v1 | Flowering | 20 | 30 | 40 | — | — | —"
        self.insert("note",created_ms=10,note=a)
        self.insert("note",created_ms=20,note=b)
        self.insert("note",created_ms=30,note=c)
        self.insert("note",profile="Room B",created_ms=40,note=a)
        self.insert("note",space="Room",created_ms=50,note=a)
        q="SELECT note FROM records WHERE profile=? AND space=? AND kind='note' AND note LIKE ? ORDER BY created_ms DESC,id DESC"
        self.assertEqual(self.db.execute(q,("Room A","Closet","Fixture control plan v1 | Vegetative | %")).fetchall(),[(b,),(a,)])
        self.assertEqual(self.db.execute(q,("Room A","Closet","Fixture control plan v1 | Flowering | %")).fetchall(),[(c,)])
    def test_target_range_records_keep_profile_scope_and_latest(self):
        a="User PPFD target v1 | Seedling | 100.0 | 300.0"
        b="User PPFD target v1 | Flowering | 600.0 | 900.0"
        self.insert("note",created_ms=10,note=a)
        self.insert("note",created_ms=20,note=b)
        self.insert("note",profile="Room B",created_ms=30,note=a)
        self.insert("note",space="Room",created_ms=40,note=a)
        self.insert("note",created_ms=50,note="Estimated PPFD (paired reference; not measured): 300")
        query="SELECT note FROM records WHERE profile=? AND space=? AND kind='note' AND note LIKE ? ORDER BY created_ms DESC,id DESC"
        self.assertEqual(self.db.execute(query,("Room A","Closet","User PPFD target v1 | %")).fetchall(),[(b,),(a,)])
    def test_raw_lab_and_sensor_check_notes_are_portable_profile_records(self):
        self.insert("note",note="RAW lab v1 | synthetic parity DN 100,200,300,400")
        self.insert("note",note="Sensor check v1 | synthetic reference observations")
        self.insert("note",profile="Room B",note="RAW lab v1 | unrelated")
        q="SELECT note FROM records WHERE profile=? AND space=? AND kind='note' ORDER BY id"
        self.assertEqual(self.db.execute(q,("Room A","Closet")).fetchall(),[
            ("RAW lab v1 | synthetic parity DN 100,200,300,400",),("Sensor check v1 | synthetic reference observations",)])
    def test_spectrum_estimate_stays_distinct_from_reference_and_profile(self):
        estimated="Spectrum-factor estimate v1 | not measured PPFD | lux 30000.0 | CF 0.0185 PPFD/lx | estimated PPFD 555.0"
        self.insert("note",note=estimated)
        self.insert("note",profile="Room B",note=estimated)
        self.insert("note",note="Plant light reference v1 | Flowering | Unknown | No external data | — | — | — | —")
        q="SELECT note FROM records WHERE profile=? AND space=? AND kind='note' AND note LIKE ?"
        self.assertEqual(self.db.execute(q,("Room A","Closet","Spectrum-factor estimate v1 | %")).fetchall(),[(estimated,)])
        rows=self.db.execute(q,("Room A","Closet","Plant light reference v1 | %")).fetchall()
        self.assertEqual(len(rows),1)
        self.assertNotIn("Spectrum-factor",rows[0][0])
    def test_existing_records_remain_after_reopen(self):
        import tempfile
        with tempfile.TemporaryDirectory() as d:
            path=Path(d)/"growmeter.db"
            conn=sqlite3.connect(path)
            conn.executescript(SCHEMA.read_text())
            conn.execute("INSERT INTO records(profile,space,kind,created_ms,note) VALUES(?,?,?,?,?)",
                         ("Room A","Closet","note",123,"existing data"))
            conn.commit();conn.close()
            reopened=sqlite3.connect(path)
            self.assertEqual(reopened.execute("SELECT note FROM records").fetchone()[0],"existing data")
            reopened.close()
if __name__=="__main__": unittest.main()
