package crypto

import (
	"bytes"
	"encoding/hex"
	"testing"
)

func TestSM3StandardVector(t *testing.T) {
	// GB/T 32905-2016 standard test vector 1: "abc"
	got := SM3Hex("abc")
	want := "66c7f0f462eeedd9d1f2d46bdc10e4e24167c4875cf2f7a2297da02b8f4ba8e0"
	if got != want {
		t.Fatalf("SM3(\"abc\") = %s, want %s", got, want)
	}
}

func TestSM4StandardVectorAndCBC(t *testing.T) {
	// GB/T 32907-2016 standard test vector
	key, _ := hex.DecodeString("0123456789abcdeffedcba9876543210")
	plain, _ := hex.DecodeString("0123456789abcdeffedcba9876543210")
	wantHex := "681edf34d206965e86b3e94f536e4246"

	cipherBlock, err := SM4EncryptBlock(key, plain)
	if err != nil {
		t.Fatalf("SM4EncryptBlock error: %v", err)
	}
	if hex.EncodeToString(cipherBlock) != wantHex {
		t.Fatalf("SM4 block = %s, want %s", hex.EncodeToString(cipherBlock), wantHex)
	}

	iv, _ := hex.DecodeString("000102030405060708090a0b0c0d0e0f")
	msg := []byte("长护险敏感档案420105194503120028")
	enc, err := SM4CBCEncrypt(key, iv, msg)
	if err != nil {
		t.Fatalf("SM4CBCEncrypt error: %v", err)
	}
	dec, err := SM4CBCDecrypt(key, iv, enc)
	if err != nil {
		t.Fatalf("SM4CBCDecrypt error: %v", err)
	}
	if !bytes.Equal(dec, msg) {
		t.Fatalf("SM4 CBC roundtrip mismatch: got %q, want %q", dec, msg)
	}
}

func TestVerifyOfflineHashChain(t *testing.T) {
	h1 := SM3Hex("GENESIS|10000|{\"action\":\"CHECK_IN\"}")
	h2 := SM3Hex(h1 + "|40000|{\"action\":\"WATERMARK\"}")

	ok, msg := VerifyOfflineHashChain([]OfflinePacket{
		{MonotonicClockMs: 10000, ClientEpochMs: 1796112000000, Payload: "{\"action\":\"CHECK_IN\"}", SM3Hash: h1},
		{MonotonicClockMs: 40000, ClientEpochMs: 1796112030000, Payload: "{\"action\":\"WATERMARK\"}", SM3Hash: h2},
	})
	if !ok {
		t.Fatalf("expected valid chain, got false: %s", msg)
	}

	// Tampered system clock
	okTamper, _ := VerifyOfflineHashChain([]OfflinePacket{
		{MonotonicClockMs: 10000, ClientEpochMs: 1796112000000, Payload: "{\"action\":\"CHECK_IN\"}", SM3Hash: h1},
		{MonotonicClockMs: 40000, ClientEpochMs: 1796111000000, Payload: "{\"action\":\"WATERMARK\"}", SM3Hash: h2},
	})
	if okTamper {
		t.Fatal("expected clock tamper rejection")
	}
}
