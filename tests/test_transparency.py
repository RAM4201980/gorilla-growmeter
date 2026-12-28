from pathlib import Path
import sqlite3
import re
import unittest

MAIN = Path(__file__).resolve().parents[1]/"app/src/main"
SOURCE = (MAIN/"java/tech/hcgt/growmeter/RecordStore.kt").read_text()
def sql(name):
    block = SOURCE.split("fun "+name+"(",1)[1]
    return re.search(r'rawQuery\("([^"]+)"',block).group(1)

class Reports(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.db.executescript((MAIN/"assets/schema.sql").read_text())

    def reading(self, t, lux, profile="A", space="Room", sensor="one", factor=1):
        self.db.execute("INSERT INTO records(profile,space,kind,created_ms,raw_lux,lux,sensor,factor) VALUES (?,?,'lux',?,?,?,?,?)",
                        (profile,space,t,lux/factor,lux,sensor,factor))

    def trend(self):
        return self.db.execute(sql("recentLux"),("A","Room","1.0","one")).fetchall()[::-1]

    def test_trend_scope(self):
        self.reading(0,100)
        self.reading(1,200,profile="B")
        self.reading(2,300,space="Tent")
        self.reading(3,400,sensor="two")
        self.reading(4,500,factor=2)
        self.assertEqual(self.trend(),[(0,100)])

    def test_history_order_and_window(self):
        for i in reversed(range(14)):
            self.reading(i,i)
        self.reading(13,99)
        self.assertEqual(self.trend(),[(i,i) for i in range(3,14)]+[(13,99)])

    def test_maps_after_restore(self):
        for name,t,label in [("A",5,"50%"),("A",1,"old"),("B",9,"private"),("A",5,"new")]:
            self.db.execute("INSERT INTO records(profile,space,kind,created_ms,note) VALUES (?,'Room','note',?,?)",
                            (name,t,"Map6|"+label+"|1.0|"+",".join(["9"]*9)))
        self.db.execute("INSERT INTO records(profile,space,kind,created_ms,note) VALUES ('A','Room','note',10,'other')")
        result=self.db.execute(sql("savedMaps"),("A","Room")).fetchall()
        self.assertEqual([n.split('|')[1] for _,n in result],["new","50%","old"])
