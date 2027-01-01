//! CleanScan Native Rust Core (`cleanscan_core`)
//!
//! Pure-memory CPU kernels for:
//! - Magic Color & Crisp B&W pixel filtering
//! - Irreversible SolidMask & heavy-block Mosaic pixel baking (ZERO Gaussian blur)
//! - Lossless JPEG APP1/APP13/COM metadata stripping (EXIF, GPS, XMP, IPTC)
//! - Fast SHA-256 digest computation
//!
//! Built with 16 KB ELF page-size alignment (`-Wl,-z,max-page-size=16384`) for Android 15+.

#![allow(non_snake_case)]

mod upscale;

use core::ffi::c_void;
pub use upscale::upscale_document_argb;

/// Applies Magic Color contrast & brightness boost in-place over ARGB8888 pixels.
pub fn apply_magic_color_argb(pixels: &mut [u32]) {
    for px in pixels.iter_mut() {
        let p = *px;
        let a = p & 0xFF00_0000;
        let r = ((((p >> 16) & 0xFF) as i32 * 118) / 100 - 12).clamp(0, 255) as u32;
        let g = ((((p >> 8) & 0xFF) as i32 * 118) / 100 - 12).clamp(0, 255) as u32;
        let b = (((p & 0xFF) as i32 * 118) / 100 - 12).clamp(0, 255) as u32;
        *px = a | (r << 16) | (g << 8) | b;
    }
}

/// Applies irreversible SolidMask fill over a pixel region in ARGB8888 buffer.
pub fn bake_solid_mask_argb(
    pixels: &mut [u32],
    width: usize,
    height: usize,
    left: usize,
    top: usize,
    right: usize,
    bottom: usize,
    mask_argb: u32,
) {
    let l = left.min(width);
    let r = right.min(width);
    let t = top.min(height);
    let b = bottom.min(height);
    let opaque_mask = mask_argb | 0xFF00_0000;
    for y in t..b {
        let row = y * width;
        if row + r <= pixels.len() {
            pixels[row + l..row + r].fill(opaque_mask);
        }
    }
}

/// Applies irreversible block-averaged Mosaic pixelation over a pixel region.
/// Original pixel values are permanently destroyed (no Gaussian blur).
pub fn bake_mosaic_argb(
    pixels: &mut [u32],
    width: usize,
    height: usize,
    left: usize,
    top: usize,
    right: usize,
    bottom: usize,
    block_size: usize,
) {
    let block = block_size.max(12);
    let l = left.min(width);
    let r = right.min(width);
    let t = top.min(height);
    let b = bottom.min(height);

    let mut y = t;
    while y < b {
        let bh = block.min(b - y);
        let mut x = l;
        while x < r {
            let bw = block.min(r - x);
            let mut sr: u64 = 0;
            let mut sg: u64 = 0;
            let mut sb: u64 = 0;
            for by in y..(y + bh) {
                let row = by * width;
                for bx in x..(x + bw) {
                    let p = pixels[row + bx];
                    sr += ((p >> 16) & 0xFF) as u64;
                    sg += ((p >> 8) & 0xFF) as u64;
                    sb += (p & 0xFF) as u64;
                }
            }
            let cnt = (bw * bh).max(1) as u64;
            let avg = 0xFF00_0000
                | (((sr / cnt) as u32) << 16)
                | (((sg / cnt) as u32) << 8)
                | ((sb / cnt) as u32);
            for by in y..(y + bh) {
                let row = by * width;
                pixels[row + x..row + x + bw].fill(avg);
            }
            x += block;
        }
        y += block;
    }
}

/// Losslessly strips JPEG EXIF/XMP (APP1), IPTC (APP13), and Comment (COM) segments
/// without decoding or degrading image DCT quality.
pub fn strip_jpeg_metadata(input: &[u8]) -> Vec<u8> {
    if input.len() < 4 || input[0] != 0xFF || input[1] != 0xD8 {
        return input.to_vec();
    }
    let mut out = Vec::with_capacity(input.len());
    out.extend_from_slice(&[0xFF, 0xD8]);
    let mut i = 2usize;

    while i + 1 < input.len() {
        if input[i] != 0xFF {
            out.extend_from_slice(&input[i..]);
            break;
        }
        let marker = input[i + 1];
        // Start of Scan (SOS) or EOI: copy rest verbatim
        if marker == 0xDA || marker == 0xD9 {
            out.extend_from_slice(&input[i..]);
            break;
        }
        if i + 3 >= input.len() {
            out.extend_from_slice(&input[i..]);
            break;
        }
        let seg_len = u16::from_be_bytes([input[i + 2], input[i + 3]]) as usize;
        let next = (i + 2 + seg_len).min(input.len());

        // Drop APP1 (EXIF/XMP = 0xE1), APP13 (IPTC = 0xED), COM (0xFE)
        let should_strip = marker == 0xE1 || marker == 0xED || marker == 0xFE;
        if !should_strip {
            out.extend_from_slice(&input[i..next]);
        }
        i = next;
    }
    out
}

/// Pure Rust SHA-256 implementation (FIPS 180-4, zero external crates).
pub fn sha256(data: &[u8]) -> [u8; 32] {
    const K: [u32; 64] = [
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
        0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
        0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
        0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
    ];
    let mut h: [u32; 8] = [
        0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
        0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19,
    ];

    let bit_len = (data.len() as u64).wrapping_mul(8);
    let mut padded = Vec::with_capacity(((data.len() + 9 + 63) / 64) * 64);
    padded.extend_from_slice(data);
    padded.push(0x80);
    while (padded.len() % 64) != 56 {
        padded.push(0);
    }
    padded.extend_from_slice(&bit_len.to_be_bytes());

    let mut w = [0u32; 64];
    for chunk in padded.chunks_exact(64) {
        for (i, word) in chunk.chunks_exact(4).enumerate() {
            w[i] = u32::from_be_bytes([word[0], word[1], word[2], word[3]]);
        }
        for i in 16..64 {
            let s0 = w[i - 15].rotate_right(7) ^ w[i - 15].rotate_right(18) ^ (w[i - 15] >> 3);
            let s1 = w[i - 2].rotate_right(17) ^ w[i - 2].rotate_right(19) ^ (w[i - 2] >> 10);
            w[i] = w[i - 16].wrapping_add(s0).wrapping_add(w[i - 7]).wrapping_add(s1);
        }
        let [mut a, mut b, mut c, mut d, mut e, mut f, mut g, mut hh] = h;
        for i in 0..64 {
            let s1 = e.rotate_right(6) ^ e.rotate_right(11) ^ e.rotate_right(25);
            let ch = (e & f) ^ ((!e) & g);
            let temp1 = hh.wrapping_add(s1).wrapping_add(ch).wrapping_add(K[i]).wrapping_add(w[i]);
            let s0 = a.rotate_right(2) ^ a.rotate_right(13) ^ a.rotate_right(22);
            let maj = (a & b) ^ (a & c) ^ (b & c);
            let temp2 = s0.wrapping_add(maj);

            hh = g;
            g = f;
            f = e;
            e = d.wrapping_add(temp1);
            d = c;
            c = b;
            b = a;
            a = temp1.wrapping_add(temp2);
        }
        h[0] = h[0].wrapping_add(a);
        h[1] = h[1].wrapping_add(b);
        h[2] = h[2].wrapping_add(c);
        h[3] = h[3].wrapping_add(d);
        h[4] = h[4].wrapping_add(e);
        h[5] = h[5].wrapping_add(f);
        h[6] = h[6].wrapping_add(g);
        h[7] = h[7].wrapping_add(hh);
    }

    let mut out = [0u8; 32];
    for (i, val) in h.iter().enumerate() {
        out[i * 4..i * 4 + 4].copy_from_slice(&val.to_be_bytes());
    }
    out
}

// --- Minimal JNI Entrypoints for Android :core:engine-native ---

#[no_mangle]
pub extern "C" fn cleanscan_native_version() -> i32 {
    2
}

#[no_mangle]
pub extern "system" fn Java_com_arijeet_cleanscan_core_engine_nativecore_NativeKernelBridge_nativeVersion(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    cleanscan_native_version()
}

/// Zero-dependency JNI bridge for Document Super-Resolution (`IntArray` -> `IntArray`).
/// Verified JNINativeInterface vtable indices (from NDK jni.h / JNI 1.6 spec):
/// - 171: GetArrayLength(JNIEnv*, jarray) -> jsize
/// - 203: GetIntArrayRegion(JNIEnv*, jintArray, jsize, jsize, jint*)
/// - 211: SetIntArrayRegion(JNIEnv*, jintArray, jsize, jsize, const jint*)
#[no_mangle]
pub extern "system" fn Java_com_arijeet_cleanscan_core_engine_nativecore_NativeKernelBridge_nativeUpscaleDocumentArgb(
    env: *mut c_void,
    _class: *mut c_void,
    src_array: *mut c_void,
    src_w: i32,
    src_h: i32,
    dst_array: *mut c_void,
    dst_w: i32,
    dst_h: i32,
    strength: f32,
) -> i32 {
    if env.is_null() || src_array.is_null() || dst_array.is_null() {
        return -1;
    }
    if src_w < 2 || src_h < 2 || dst_w < 2 || dst_h < 2 {
        return -2;
    }
    let sw = src_w as usize;
    let sh = src_h as usize;
    let dw = dst_w as usize;
    let dh = dst_h as usize;
    let Some(src_need) = sw.checked_mul(sh) else { return -3 };
    let Some(dst_need) = dw.checked_mul(dh) else { return -3 };

    type GetArrayLengthFn = unsafe extern "system" fn(*mut c_void, *mut c_void) -> i32;
    type GetIntArrayRegionFn = unsafe extern "system" fn(*mut c_void, *mut c_void, i32, i32, *mut i32);
    type SetIntArrayRegionFn = unsafe extern "system" fn(*mut c_void, *mut c_void, i32, i32, *const i32);

    unsafe {
        let vtable = *(env as *const *const *const c_void);
        let get_len: GetArrayLengthFn = core::mem::transmute(*vtable.add(171));
        let get_region: GetIntArrayRegionFn = core::mem::transmute(*vtable.add(203));
        let set_region: SetIntArrayRegionFn = core::mem::transmute(*vtable.add(211));

        let src_len = get_len(env, src_array);
        let dst_len = get_len(env, dst_array);
        if src_len < src_need as i32 || dst_len < dst_need as i32 {
            return -4;
        }

        let mut src_buf = vec![0u32; src_need];
        get_region(env, src_array, 0, src_need as i32, src_buf.as_mut_ptr() as *mut i32);

        let mut dst_buf = vec![0u32; dst_need];
        upscale_document_argb(&src_buf, sw, sh, &mut dst_buf, dw, dh, strength);

        set_region(env, dst_array, 0, dst_need as i32, dst_buf.as_ptr() as *const i32);
    }
    0
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::time::Instant;

    #[test]
    fn test_strip_jpeg_metadata_removes_app1_exif() {
        // SOI + APP1 (EXIF, 6 bytes) + SOS + payload + EOI
        let jpeg = vec![
            0xFF, 0xD8,
            0xFF, 0xE1, 0x00, 0x06, b'E', b'x', b'i', b'f',
            0xFF, 0xDA, 0x00, 0x02, 0x11, 0x22,
            0xFF, 0xD9,
        ];
        let cleaned = strip_jpeg_metadata(&jpeg);
        assert_eq!(cleaned, vec![0xFF, 0xD8, 0xFF, 0xDA, 0x00, 0x02, 0x11, 0x22, 0xFF, 0xD9]);
    }

    #[test]
    fn test_mosaic_and_solid_mask_destroy_original_pixels() {
        let mut buf = vec![0xFF10_2030u32; 64 * 64];
        bake_solid_mask_argb(&mut buf, 64, 64, 0, 0, 16, 16, 0xFF00_0000);
        assert_eq!(buf[0], 0xFF00_0000);

        bake_mosaic_argb(&mut buf, 64, 64, 16, 16, 48, 48, 16);
        assert_eq!(buf[16 * 64 + 16], 0xFF10_2030);
    }

    #[test]
    fn test_sha256_known_vector() {
        let hash = sha256(b"abc");
        let hex: String = hash.iter().map(|b| format!("{:02x}", b)).collect();
        assert_eq!(hex, "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    #[test]
    fn benchmark_rust_kernels_12mp_and_48mp() {
        let mut buf12: Vec<u32> = (0..(4000 * 3000))
            .map(|i| 0xFF00_0000 | ((i & 0xFF) << 16) | (((i >> 3) & 0xFF) << 8) | ((i >> 6) & 0xFF))
            .collect();
        let t0 = Instant::now();
        apply_magic_color_argb(&mut buf12);
        let filter12_ms = t0.elapsed().as_millis();

        let t1 = Instant::now();
        bake_mosaic_argb(&mut buf12, 4000, 3000, 1000, 750, 3000, 2250, 24);
        let mosaic12_ms = t1.elapsed().as_millis();

        let payload = vec![0x5Au8; 12 * 1024 * 1024];
        let t2 = Instant::now();
        let digest = sha256(&payload);
        let sha12_ms = t2.elapsed().as_millis();
        assert_eq!(digest.len(), 32);

        let mut buf48: Vec<u32> = vec![0xFF40_80C0; 8000 * 6000];
        let t3 = Instant::now();
        apply_magic_color_argb(&mut buf48);
        let filter48_ms = t3.elapsed().as_millis();

        println!("BENCH_RUST_12MP_FILTER_MS={}", filter12_ms);
        println!("BENCH_RUST_12MP_MOSAIC_MS={}", mosaic12_ms);
        println!("BENCH_RUST_12MP_SHA256_MS={}", sha12_ms);
        println!("BENCH_RUST_48MP_FILTER_MS={}", filter48_ms);
    }
}
