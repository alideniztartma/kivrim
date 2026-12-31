import unittest
from compare import compare

class TestComparison(unittest.TestCase):
    def setUp(self):
        self.rows=[dict(app=app,model_sha256="a"*64,config="synthetic",prompt_id="p1",
                        round=str(i),first_ms=100,tokens_s=10 if app=="kivrim" else 20)
                   for i in range(5) for app in ("kivrim","pocketpal")]

    def test_median(self):
        self.rows[0]["tokens_s"]=300
        self.assertEqual(list(compare(self.rows).values()),[(5,1,0.5)])

    def test_bad_data(self):
        for rows in ([],self.rows[:-1],self.rows[:-2],self.rows+self.rows):
            with self.assertRaises(ValueError): compare(rows)
        self.rows[0]["first_ms"]=float("nan")
        with self.assertRaises(ValueError): compare(self.rows)
