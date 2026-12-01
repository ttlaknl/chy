package crypto

import (
	"crypto/subtle"
	"encoding/binary"
	"encoding/hex"
	"errors"
	"fmt"
	"math/bits"
)

// ============================================================================
// GB/T 32905 SM3 Cryptographic Hash Function (Pure Go)
// ============================================================================

var sm3IV = [8]uint32{
	0x7380166f, 0x4914b2b9, 0x172442d7, 0xda8a0600,
	0xa96f30bc, 0x163138aa, 0xe38dee4d, 0xb0fb0e4e,
}

func sm3T(j int) uint32 {
	if j < 16 {
		return 0x79cc4519
	}
	return 0x7a879d8a
}

func sm3FF(x, y, z uint32, j int) uint32 {
	if j < 16 {
		return x ^ y ^ z
	}
	return (x & y) | (x & z) | (y & z)
}

func sm3GG(x, y, z uint32, j int) uint32 {
	if j < 16 {
		return x ^ y ^ z
	}
	return (x & y) | (^x & z)
}

func sm3P0(x uint32) uint32 {
	return x ^ bits.RotateLeft32(x, 9) ^ bits.RotateLeft32(x, 17)
}

func sm3P1(x uint32) uint32 {
	return x ^ bits.RotateLeft32(x, 15) ^ bits.RotateLeft32(x, 23)
}

// SM3Sum computes the 32-byte GB/T 32905 SM3 digest.
func SM3Sum(data []byte) [32]byte {
	bitLen := uint64(len(data)) * 8
	padded := make([]byte, len(data)+1)
	copy(padded, data)
	padded[len(data)] = 0x80
	for len(padded)%64 != 56 {
		padded = append(padded, 0)
	}
	var lenBuf [8]byte
	binary.BigEndian.PutUint64(lenBuf[:], bitLen)
	padded = append(padded, lenBuf[:]...)

	v := sm3IV
	for i := 0; i < len(padded); i += 64 {
		var w [68]uint32
		var w1 [64]uint32
		for j := 0; j < 16; j++ {
			w[j] = binary.BigEndian.Uint32(padded[i+j*4 : i+(j+1)*4])
		}
		for j := 16; j < 68; j++ {
			w[j] = sm3P1(w[j-16]^w[j-9]^bits.RotateLeft32(w[j-3], 15)) ^ bits.RotateLeft32(w[j-13], 7) ^ w[j-6]
		}
		for j := 0; j < 64; j++ {
			w1[j] = w[j] ^ w[j+4]
		}

		a, b, c, d, e, f, g, h := v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7]
		for j := 0; j < 64; j++ {
			tRot := bits.RotateLeft32(sm3T(j), j%32)
			ss1 := bits.RotateLeft32(bits.RotateLeft32(a, 12)+e+tRot, 7)
			ss2 := ss1 ^ bits.RotateLeft32(a, 12)
			tt1 := sm3FF(a, b, c, j) + d + ss2 + w1[j]
			tt2 := sm3GG(e, f, g, j) + h + ss1 + w[j]
			d = c
			c = bits.RotateLeft32(b, 9)
			b = a
			a = tt1
			h = g
			g = bits.RotateLeft32(f, 19)
			f = e
			e = sm3P0(tt2)
		}
		v[0] ^= a
		v[1] ^= b
		v[2] ^= c
		v[3] ^= d
		v[4] ^= e
		v[5] ^= f
		v[6] ^= g
		v[7] ^= h
	}

	var out [32]byte
	for i := 0; i < 8; i++ {
		binary.BigEndian.PutUint32(out[i*4:(i+1)*4], v[i])
	}
	return out
}

// SM3Hex returns the lowercase hexadecimal SM3 digest of a string.
func SM3Hex(input string) string {
	sum := SM3Sum([]byte(input))
	return hex.EncodeToString(sum[:])
}

// ============================================================================
// GB/T 32907 SM4 Block Cipher + CBC PKCS7 (Pure Go)
// ============================================================================

var sm4Sbox = [256]byte{
	0xd6, 0x90, 0xe9, 0xfe, 0xcc, 0xe1, 0x3d, 0xb7, 0x16, 0xb6, 0x14, 0xc2, 0x28, 0xfb, 0x2c, 0x05,
	0x2b, 0x67, 0x9a, 0x76, 0x2a, 0xbe, 0x04, 0xc3, 0xaa, 0x44, 0x13, 0x26, 0x49, 0x86, 0x06, 0x99,
	0x9c, 0x42, 0x50, 0xf4, 0x91, 0xef, 0x98, 0x7a, 0x33, 0x54, 0x0b, 0x43, 0xed, 0xcf, 0xac, 0x62,
	0xe4, 0xb3, 0x1c, 0xa9, 0xc9, 0x08, 0xe8, 0x95, 0x80, 0xdf, 0x94, 0xfa, 0x75, 0x8f, 0x3f, 0xa6,
	0x47, 0x07, 0xa7, 0xfc, 0xf3, 0x73, 0x17, 0xba, 0x83, 0x59, 0x3c, 0x19, 0xe6, 0x85, 0x4f, 0xa8,
	0x68, 0x6b, 0x81, 0xb2, 0x71, 0x64, 0xda, 0x8b, 0xf8, 0xeb, 0x0f, 0x4b, 0x70, 0x56, 0x9d, 0x35,
	0x1e, 0x24, 0x0e, 0x5e, 0x63, 0x58, 0xd1, 0xa2, 0x25, 0x22, 0x7c, 0x3b, 0x01, 0x21, 0x78, 0x87,
	0xd4, 0x00, 0x46, 0x57, 0x9f, 0xd3, 0x27, 0x52, 0x4c, 0x36, 0x02, 0xe7, 0xa0, 0xc4, 0xc8, 0x9e,
	0xea, 0xbf, 0x8a, 0xd2, 0x40, 0xc7, 0x38, 0xb5, 0xa3, 0xf7, 0xf2, 0xce, 0xf9, 0x61, 0x15, 0xa1,
	0xe0, 0xae, 0x5d, 0xa4, 0x9b, 0x34, 0x1a, 0x55, 0xad, 0x93, 0x32, 0x30, 0xf5, 0x8c, 0xb1, 0xe3,
	0x1d, 0xf6, 0xe2, 0x2e, 0x82, 0x66, 0xca, 0x60, 0xc0, 0x29, 0x23, 0xab, 0x0d, 0x53, 0x4e, 0x6f,
	0xd5, 0xdb, 0x37, 0x45, 0xde, 0xfd, 0x8e, 0x2f, 0x03, 0xff, 0x6a, 0x72, 0x6d, 0x6c, 0x5b, 0x51,
	0x8d, 0x1b, 0xaf, 0x92, 0xbb, 0xdd, 0xbc, 0x7f, 0x11, 0xd9, 0x5c, 0x41, 0x1f, 0x10, 0x5a, 0xd8,
	0x0a, 0xc1, 0x31, 0x88, 0xa5, 0xcd, 0x7b, 0xbd, 0x2d, 0x74, 0xd0, 0x12, 0xb8, 0xe5, 0xb4, 0xb0,
	0x89, 0x69, 0x97, 0x4a, 0x0c, 0x96, 0x77, 0x7e, 0x65, 0xb9, 0xf1, 0x09, 0xc5, 0x6e, 0xc6, 0x84,
	0x18, 0xf0, 0x7d, 0xec, 0x3a, 0xdc, 0x4d, 0x20, 0x79, 0xee, 0x5f, 0x3e, 0xd7, 0xcb, 0x39, 0x48,
}

var sm4FK = [4]uint32{0xa3b1bac6, 0x56aa3350, 0x677d9197, 0xb27022dc}

var sm4CK = [32]uint32{
	0x00070e15, 0x1c232a31, 0x383f464d, 0x545b6269,
	0x70777e85, 0x8c939aa1, 0xa8afb6bd, 0xc4cbd2d9,
	0xe0e7eef5, 0xfc030a11, 0x181f262d, 0x343b4249,
	0x50575e65, 0x6c737a81, 0x888f969d, 0xa4abb2b9,
	0xc0c7ced5, 0xdce3eaf1, 0xf8ff060d, 0x141b2229,
	0x30373e45, 0x4c535a61, 0x686f767d, 0x848b9299,
	0xa0a7aeb5, 0xbcc3cad1, 0xd8dfe6ed, 0xf4fb0209,
	0x10171e25, 0x2c333a41, 0x484f565d, 0x646b7279,
}

func sm4Tau(a uint32) uint32 {
	return uint32(sm4Sbox[byte(a>>24)])<<24 |
		uint32(sm4Sbox[byte(a>>16)])<<16 |
		uint32(sm4Sbox[byte(a>>8)])<<8 |
		uint32(sm4Sbox[byte(a)])
}

func sm4L(b uint32) uint32 {
	return b ^ bits.RotateLeft32(b, 2) ^ bits.RotateLeft32(b, 10) ^ bits.RotateLeft32(b, 18) ^ bits.RotateLeft32(b, 24)
}

func sm4LPrime(b uint32) uint32 {
	return b ^ bits.RotateLeft32(b, 13) ^ bits.RotateLeft32(b, 23)
}

func sm4RoundKeys(key []byte) ([32]uint32, error) {
	var rk [32]uint32
	if len(key) != 16 {
		return rk, errors.New("SM4 key must be 16 bytes")
	}
	var k [36]uint32
	for i := 0; i < 4; i++ {
		k[i] = binary.BigEndian.Uint32(key[i*4:(i+1)*4]) ^ sm4FK[i]
	}
	for i := 0; i < 32; i++ {
		t := sm4Tau(k[i+1] ^ k[i+2] ^ k[i+3] ^ sm4CK[i])
		k[i+4] = k[i] ^ sm4LPrime(t)
		rk[i] = k[i+4]
	}
	return rk, nil
}

func sm4CryptBlock(rk [32]uint32, dst, src []byte, encrypt bool) {
	var x [36]uint32
	for i := 0; i < 4; i++ {
		x[i] = binary.BigEndian.Uint32(src[i*4 : (i+1)*4])
	}
	for i := 0; i < 32; i++ {
		key := rk[i]
		if !encrypt {
			key = rk[31-i]
		}
		t := sm4Tau(x[i+1] ^ x[i+2] ^ x[i+3] ^ key)
		x[i+4] = x[i] ^ sm4L(t)
	}
	for i := 0; i < 4; i++ {
		binary.BigEndian.PutUint32(dst[i*4:(i+1)*4], x[35-i])
	}
}

func SM4EncryptBlock(key, block []byte) ([]byte, error) {
	if len(block) != 16 {
		return nil, errors.New("SM4 block must be 16 bytes")
	}
	rk, err := sm4RoundKeys(key)
	if err != nil {
		return nil, err
	}
	out := make([]byte, 16)
	sm4CryptBlock(rk, out, block, true)
	return out, nil
}

func SM4CBCEncrypt(key, iv, plaintext []byte) ([]byte, error) {
	if len(iv) != 16 {
		return nil, errors.New("SM4 IV must be 16 bytes")
	}
	rk, err := sm4RoundKeys(key)
	if err != nil {
		return nil, err
	}
	pad := 16 - (len(plaintext) % 16)
	padded := make([]byte, len(plaintext)+pad)
	copy(padded, plaintext)
	for i := len(plaintext); i < len(padded); i++ {
		padded[i] = byte(pad)
	}

	out := make([]byte, len(padded))
	prev := make([]byte, 16)
	copy(prev, iv)
	for i := 0; i < len(padded); i += 16 {
		block := make([]byte, 16)
		for j := 0; j < 16; j++ {
			block[j] = padded[i+j] ^ prev[j]
		}
		sm4CryptBlock(rk, out[i:i+16], block, true)
		copy(prev, out[i:i+16])
	}
	return out, nil
}

func SM4CBCDecrypt(key, iv, ciphertext []byte) ([]byte, error) {
	if len(iv) != 16 || len(ciphertext) == 0 || len(ciphertext)%16 != 0 {
		return nil, errors.New("invalid SM4 CBC ciphertext or IV")
	}
	rk, err := sm4RoundKeys(key)
	if err != nil {
		return nil, err
	}
	out := make([]byte, len(ciphertext))
	prev := make([]byte, 16)
	copy(prev, iv)
	for i := 0; i < len(ciphertext); i += 16 {
		dec := make([]byte, 16)
		sm4CryptBlock(rk, dec, ciphertext[i:i+16], false)
		for j := 0; j < 16; j++ {
			out[i+j] = dec[j] ^ prev[j]
		}
		copy(prev, ciphertext[i:i+16])
	}
	pad := int(out[len(out)-1])
	if pad < 1 || pad > 16 {
		return nil, errors.New("invalid PKCS7 padding")
	}
	return out[:len(out)-pad], nil
}

// OfflinePacket represents an encrypted weak-network check-in/evidence item.
type OfflinePacket struct {
	MonotonicClockMs int64  `json:"monotonicClockMs"`
	ClientEpochMs    int64  `json:"clientEpochMs"`
	Payload          string `json:"payload"`
	SM3Hash          string `json:"sm3Hash"`
}

// VerifyOfflineHashChain validates monotonic clock progression and SM3 hash chain integrity.
func VerifyOfflineHashChain(packets []OfflinePacket) (bool, string) {
	if len(packets) == 0 {
		return false, "empty offline packets"
	}
	prevHash := "GENESIS"
	var prevMono, prevEpoch int64 = -1, -1
	for i, pkt := range packets {
		if prevMono >= 0 {
			monoDelta := pkt.MonotonicClockMs - prevMono
			epochDelta := pkt.ClientEpochMs - prevEpoch
			diff := epochDelta - monoDelta
			if diff < 0 {
				diff = -diff
			}
			if monoDelta <= 0 || diff > 60000 {
				return false, fmt.Sprintf("packet[%d] monotonic clock anomaly (monoDelta=%d, epochDelta=%d)", i, monoDelta, epochDelta)
			}
		}
		expected := SM3Hex(fmt.Sprintf("%s|%d|%s", prevHash, pkt.MonotonicClockMs, pkt.Payload))
		if subtle.ConstantTimeCompare([]byte(expected), []byte(pkt.SM3Hash)) != 1 {
			return false, fmt.Sprintf("packet[%d] SM3 hash chain mismatch", i)
		}
		prevHash = expected
		prevMono = pkt.MonotonicClockMs
		prevEpoch = pkt.ClientEpochMs
	}
	return true, "VERIFIED"
}
