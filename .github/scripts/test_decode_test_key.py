#!/usr/bin/env python3
import unittest

from decode_test_key import decode_standard_base64


class DecodeTestKeyTest(unittest.TestCase):
    def test_standard_alphabet_and_padding(self):
        self.assertEqual(decode_standard_base64("Zm9v"), b"foo")
        self.assertEqual(decode_standard_base64("Zg=="), b"f")
        self.assertEqual(decode_standard_base64("Zm8="), b"fo")
        self.assertEqual(decode_standard_base64("+/8="), bytes([251, 255]))

    def test_all_ascii_transport_whitespace(self):
        self.assertEqual(decode_standard_base64(" Z\tm\r\n9\v\f v \n"), b"foo")
        self.assertEqual(decode_standard_base64("Z g =\r\n="), b"f")

    def test_rejects_nonstandard_alphabet_and_padding(self):
        for invalid in ("-_8=", "Zg", "Zg===", "Z=g=", "Zm9v=", "Zh==",
                        "Zm9=", "Zm9v!", '"Zm9v"', r"Zm9v\n", "Zm9v\0",
                        "Zm9v\u00a0", "Zm9v\ufeff", "", " \r\n"):
            with self.subTest(case=repr(invalid)):
                with self.assertRaises(ValueError):
                    decode_standard_base64(invalid)


if __name__ == "__main__":
    unittest.main()
